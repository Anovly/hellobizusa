package com.hellobizusa.identity.internal;

import com.hellobizusa.shared.security.TokenRevocation;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Rejects sign-in tokens issued before the account's last password change.
 * Results are cached for 60 seconds so normal requests don't hit the database every time.
 */
@Component
class PasswordChangeRevocation implements TokenRevocation {
    private static final long TTL_MILLIS = 60_000;
    private record Entry(Optional<Instant> changedAt, long loadedAt) {}

    private final OwnerAccountRepository owners;
    private final Map<UUID, Entry> cache = new ConcurrentHashMap<>();

    PasswordChangeRevocation(OwnerAccountRepository owners) { this.owners = owners; }

    @Override
    public boolean isRevoked(UUID subject, Instant issuedAt) {
        long now = System.currentTimeMillis();
        Entry e = cache.get(subject);
        if (e == null || now - e.loadedAt() > TTL_MILLIS) {
            e = new Entry(owners.findPasswordChangedAt(subject), now);
            if (cache.size() > 50_000) cache.clear();
            cache.put(subject, e);
        }
        return e.changedAt().map(changed -> issuedAt.isBefore(changed)).orElse(false);
    }

    void changed(UUID subject, Instant changedAt) {
        cache.put(subject, new Entry(Optional.ofNullable(changedAt), System.currentTimeMillis()));
    }
}
