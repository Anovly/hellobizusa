package com.hellobizusa.shared.storage;

import com.hellobizusa.shared.AppProperties;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * Production storage on Cloudflare R2 (S3-compatible API).
 * publicBaseUrl should be the bucket's public domain, e.g. https://media.hellobizusa.com
 */
@Service
@ConditionalOnProperty(name = "hellobiz.storage.type", havingValue = "r2")
class R2StorageService implements StorageService {
    private final S3Client s3;
    private final String bucket;
    private final String baseUrl;

    R2StorageService(AppProperties props) {
        AppProperties.R2 r2 = props.storage().r2();
        this.bucket = r2.bucket();
        this.baseUrl = props.storage().publicBaseUrl();
        this.s3 = S3Client.builder()
            .endpointOverride(URI.create("https://" + r2.accountId() + ".r2.cloudflarestorage.com"))
            .region(Region.of("auto"))
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(r2.accessKeyId(), r2.secretAccessKey())))
            .build();
    }

    @Override
    public StoredFile store(MultipartFile file, String folder) {
        String key = folder + "/" + UUID.randomUUID() + "." + MediaTypes.extension(file.getContentType());
        try {
            s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(file.getContentType())
                    .cacheControl("public, max-age=31536000, immutable").build(),
                RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new StoredFile(key, baseUrl + "/" + key, file.getContentType(), file.getSize());
    }

    @Override
    public void delete(String key) {
        s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
    }
}
