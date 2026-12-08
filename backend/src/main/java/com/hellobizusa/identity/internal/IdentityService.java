package com.hellobizusa.identity.internal;

import com.hellobizusa.identity.IdentityApi;
import com.hellobizusa.identity.OwnerView;
import com.hellobizusa.identity.Plan;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.ClientInfo;
import com.hellobizusa.shared.events.Events.OwnerRegistered;
import com.hellobizusa.shared.events.Events.PasswordChanged;
import org.springframework.web.server.ResponseStatusException;
import com.hellobizusa.shared.security.TokenService;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class IdentityService implements IdentityApi {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OwnerAccountRepository owners;
    private final VerificationCodeRepository codes;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final CodeSender codeSender;
    private final ApplicationEventPublisher events;
    private final Duration stepUpWindow;
    private final PasswordChangeRevocation revocation;

    IdentityService(OwnerAccountRepository owners, VerificationCodeRepository codes, PasswordEncoder passwords,
                    TokenService tokens, CodeSender codeSender, ApplicationEventPublisher events,
                    PasswordChangeRevocation revocation,
                    @Value("${hellobiz.security.step-up-minutes:30}") long stepUpMinutes,
                    @Value("${hellobiz.sms.phone-codes:true}") boolean phoneCodes) {
        this.phoneCodes = phoneCodes;
        this.revocation = revocation;
        this.stepUpWindow = Duration.ofMinutes(stepUpMinutes);
        this.owners = owners;
        this.codes = codes;
        this.passwords = passwords;
        this.tokens = tokens;
        this.codeSender = codeSender;
        this.events = events;
    }

    /**
     * Phone codes on/off (PHONE_CODES_ENABLED). Off = only the email code is checked; the phone number is
     * still saved and the team confirms it by phone before approving a listing. Turn back on once SMS works.
     */
    private final boolean phoneCodes;

    public boolean phoneCodesEnabled() { return phoneCodes; }

    public record Session(String token, OwnerView owner) {}

    public Session register(String email, String password, String fullName, String phone) {
        if (owners.existsByEmailIgnoreCase(email)) throw ApiErrors.conflict("An account with this email already exists. Please sign in.");
        OwnerAccount acc = owners.save(new OwnerAccount(email, passwords.encode(password), fullName, phone, OwnerAccount.Role.OWNER));
        events.publishEvent(new OwnerRegistered(acc.getId(), acc.getEmail(), fullName, phone));
        sendCode(acc.getId(), VerificationCode.Channel.EMAIL);
        if (phoneCodes && phone != null && !phone.isBlank()) sendCode(acc.getId(), VerificationCode.Channel.PHONE);
        return session(acc);
    }

    public Session login(String email, String password, boolean adminOnly) {
        OwnerAccount acc = owners.findByEmailIgnoreCase(email.trim())
            .filter(a -> passwords.matches(password, a.getPasswordHash()))
            .orElseThrow(() -> ApiErrors.badRequest("Email or password is not correct."));
        if (adminOnly && acc.getRole() != OwnerAccount.Role.ADMIN) throw ApiErrors.forbidden("This account is not an admin.");
        acc.touchLogin();
        return session(acc);
    }

    @Transactional(readOnly = true)
    public OwnerView me(UUID id) {
        return owners.findById(id).map(a -> a.view(stepUpWindow, phoneCodes)).orElseThrow(() -> ApiErrors.notFound("Account"));
    }

    /** Sends a code to the email AND the phone on file (step-up before uploads and requests). */
    public void sendBothCodes(UUID ownerId) {
        sendCode(ownerId, VerificationCode.Channel.EMAIL);
        if (phoneCodes) sendCode(ownerId, VerificationCode.Channel.PHONE);
    }

    /** Confirms both codes; the owner can then upload and submit for the step-up window. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public OwnerView confirmBothCodes(UUID ownerId, String emailCode, String phoneCode) {
        confirmCode(ownerId, VerificationCode.Channel.EMAIL, emailCode);
        if (phoneCodes) {
            if (phoneCode == null || phoneCode.isBlank()) throw ApiErrors.badRequest("Enter the 6-digit phone code.");
            confirmCode(ownerId, VerificationCode.Channel.PHONE, phoneCode);
        }
        return me(ownerId);
    }

    public OwnerView updateProfile(UUID id, String fullName, String phone) {
        OwnerAccount acc = owners.findById(id).orElseThrow(() -> ApiErrors.notFound("Account"));
        if (fullName != null && !fullName.isBlank()) acc.setFullName(fullName.trim());
        if (phone != null && !phone.equals(acc.view().phone())) acc.setPhone(phone);
        return acc.view();
    }

    /** channel = "EMAIL" or "PHONE". Sends a fresh 6-digit code (valid 10 minutes). */
    public void sendCode(UUID ownerId, String channel) {
        sendCode(ownerId, parse(channel));
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public OwnerView confirmCode(UUID ownerId, String channel, String code) {
        return confirmCode(ownerId, parse(channel), code);
    }

    private static VerificationCode.Channel parse(String channel) {
        try {
            return VerificationCode.Channel.valueOf(channel.trim().toUpperCase());
        } catch (RuntimeException e) {
            throw ApiErrors.badRequest("channel must be EMAIL or PHONE");
        }
    }

    void sendCode(UUID ownerId, VerificationCode.Channel channel) {
        OwnerAccount acc = owners.findById(ownerId).orElseThrow(() -> ApiErrors.notFound("Account"));
        String code = "%06d".formatted(RANDOM.nextInt(1_000_000));
        codes.save(new VerificationCode(ownerId, channel, ClientInfo.sha256(ownerId + ":" + code), Instant.now().plus(Duration.ofMinutes(10))));
        if (channel == VerificationCode.Channel.PHONE && !phoneCodes)
            throw ApiErrors.badRequest("Phone codes are coming soon. For now, only your email needs a code.");
        if (channel == VerificationCode.Channel.EMAIL) codeSender.sendEmailCode(acc.getEmail(), code);
        else {
            String phone = acc.view().phone();
            if (phone == null || phone.isBlank()) throw ApiErrors.badRequest("Add a phone number first.");
            codeSender.sendSmsCode(phone, code);
        }
    }

    OwnerView confirmCode(UUID ownerId, VerificationCode.Channel channel, String code) {
        VerificationCode vc = codes.findFirstByOwnerIdAndChannelOrderByExpiresAtDesc(ownerId, channel)
            .filter(VerificationCode::usable)
            .orElseThrow(() -> ApiErrors.badRequest("That code has expired. Please request a new one."));
        if (!vc.getCodeHash().equals(ClientInfo.sha256(ownerId + ":" + code.trim()))) {
            vc.failedAttempt();
            throw ApiErrors.badRequest("That code is not correct.");
        }
        vc.use();
        OwnerAccount acc = owners.findById(ownerId).orElseThrow();
        if (channel == VerificationCode.Channel.EMAIL) acc.markEmailVerified(); else acc.markPhoneVerified();
        return acc.view(stepUpWindow, phoneCodes);
    }

    // ---- passwords ----

    /** Signed-in change. Owners also need fresh email + phone codes (step-up); everyone needs the current password. */
    public Session changePassword(UUID id, String currentPassword, String newPassword) {
        OwnerAccount acc = owners.findById(id).orElseThrow(() -> ApiErrors.notFound("Account"));
        if (!passwords.matches(currentPassword, acc.getPasswordHash())) throw ApiErrors.badRequest("Your current password is not correct.");
        if (acc.getRole() == OwnerAccount.Role.OWNER) requireRecentVerification(id);
        if (passwords.matches(newPassword, acc.getPasswordHash())) throw ApiErrors.badRequest("Choose a password you haven't used here before.");
        acc.changePassword(passwords.encode(newPassword));
        revocation.changed(id, acc.getPasswordChangedAt());
        events.publishEvent(new PasswordChanged(id, acc.getEmail(), acc.view().fullName(), false));
        return session(acc);          // this device stays signed in; every other device is signed out
    }

    /**
     * Forgot password, step 1: sends codes to the account's email (and phone, if it has one).
     * Says nothing about whether the email exists, so nobody can test which emails have accounts.
     */
    public void startPasswordReset(String email) {
        owners.findByEmailIgnoreCase(email.trim()).ifPresent(acc -> {
            sendCode(acc.getId(), VerificationCode.Channel.EMAIL);
            if (phoneCodes && acc.getPhone() != null && !acc.getPhone().isBlank()) sendCode(acc.getId(), VerificationCode.Channel.PHONE);
        });
    }

    /** Forgot password, step 2: both codes must be right; then the new password is set and all devices are signed out. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void finishPasswordReset(String email, String emailCode, String phoneCode, String newPassword) {
        OwnerAccount acc = owners.findByEmailIgnoreCase(email.trim())
            .orElseThrow(() -> ApiErrors.badRequest("Those codes are not correct or have expired. Please request new ones."));
        boolean needsPhone = phoneCodes && acc.getPhone() != null && !acc.getPhone().isBlank();
        VerificationCode ec = usableCode(acc.getId(), VerificationCode.Channel.EMAIL);
        VerificationCode pc = needsPhone ? usableCode(acc.getId(), VerificationCode.Channel.PHONE) : null;
        boolean emailOk = ec != null && matches(acc.getId(), ec, emailCode);
        boolean phoneOk = !needsPhone || (pc != null && matches(acc.getId(), pc, phoneCode));
        if (!emailOk || !phoneOk) {
            if (ec != null && !emailOk) ec.failedAttempt();
            if (pc != null && !phoneOk) pc.failedAttempt();
            throw ApiErrors.badRequest(needsPhone
                ? "The email code or phone code is not correct or has expired. Please check both or request new ones."
                : "That code is not correct or has expired. Please request a new one.");
        }
        ec.use();
        acc.markEmailVerified();
        if (pc != null) { pc.use(); acc.markPhoneVerified(); }
        acc.changePassword(passwords.encode(newPassword));
        revocation.changed(acc.getId(), acc.getPasswordChangedAt());
        events.publishEvent(new PasswordChanged(acc.getId(), acc.getEmail(), acc.view().fullName(), true));
    }

    private VerificationCode usableCode(UUID ownerId, VerificationCode.Channel channel) {
        return codes.findFirstByOwnerIdAndChannelOrderByExpiresAtDesc(ownerId, channel).filter(VerificationCode::usable).orElse(null);
    }

    private static boolean matches(UUID ownerId, VerificationCode vc, String code) {
        return code != null && vc.getCodeHash().equals(ClientInfo.sha256(ownerId + ":" + code.trim()));
    }

    // ---- admin ----
    @Transactional(readOnly = true)
    public Page<OwnerView> search(String q, int page) {
        PageRequest pr = PageRequest.of(page, 25, Sort.by(Sort.Direction.DESC, "createdAt"));
        String s = q == null ? "" : q.trim();
        return owners.findByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(s, s, pr).map(OwnerAccount::view);
    }

    public OwnerView setPlan(UUID ownerId, Plan plan) {
        OwnerAccount acc = owners.findById(ownerId).orElseThrow(() -> ApiErrors.notFound("Account"));
        acc.setPlan(plan);
        return acc.view();
    }

    /** Creates the first admin at startup when hellobiz.admin.* is set. */
    void ensureAdmin(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) return;
        if (owners.existsByEmailIgnoreCase(email)) return;
        OwnerAccount admin = new OwnerAccount(email, passwords.encode(password), "HelloBizUSA Admin", null, OwnerAccount.Role.ADMIN);
        admin.markEmailVerified();
        owners.save(admin);
    }

    private Session session(OwnerAccount acc) {
        List<String> roles = acc.getRole() == OwnerAccount.Role.ADMIN ? List.of("ADMIN", "OWNER") : List.of("OWNER");
        return new Session(tokens.issue(acc.getId(), acc.getEmail(), roles), acc.view());
    }

    // ---- IdentityApi ----
    @Override @Transactional(readOnly = true)
    public Optional<OwnerView> findOwner(UUID ownerId) { return owners.findById(ownerId).map(OwnerAccount::view); }

    @Override @Transactional(readOnly = true)
    public Plan planOf(UUID ownerId) { return owners.findById(ownerId).map(OwnerAccount::getPlan).orElse(Plan.FREE); }

    @Override @Transactional(readOnly = true)
    public long countOwners() { return owners.count(); }

    @Override @Transactional(readOnly = true)
    public boolean hasRecentVerification(UUID ownerId) {
        return owners.findById(ownerId)
            .map(a -> a.view(stepUpWindow, phoneCodes).verifiedUntil())
            .map(until -> Instant.now().isBefore(until))
            .orElse(false);
    }
}
