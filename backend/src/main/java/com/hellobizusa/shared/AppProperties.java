package com.hellobizusa.shared;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings shared by all modules ({@code hellobiz.*} in application.yml). */
@ConfigurationProperties("hellobiz")
public record AppProperties(Jwt jwt, List<String> corsOrigins, Storage storage, Reviews reviews, Admin admin) {

    public record Jwt(String secret, Duration ttl) {}

    /** type = local (disk, for development) or r2 (Cloudflare R2, S3-compatible). */
    public record Storage(String type, String dir, String publicBaseUrl, R2 r2) {}

    public record R2(String accountId, String bucket, String accessKeyId, String secretAccessKey) {}

    /** Stars are shown only once a business has at least this many reviews. */
    public record Reviews(int minToShowStars) {}

    /** Optional first admin account, created at startup if it does not exist. */
    public record Admin(String email, String password) {}
}
