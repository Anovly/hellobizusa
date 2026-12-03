package com.hellobizusa.shared.storage;

import com.hellobizusa.shared.AppProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Development storage: files on disk, served by the app under /media/**. */
@Service
@ConditionalOnProperty(name = "hellobiz.storage.type", havingValue = "local", matchIfMissing = true)
class LocalStorageService implements StorageService {
    private final Path root;
    private final String baseUrl;

    LocalStorageService(AppProperties props) {
        this.root = Path.of(props.storage().dir()).toAbsolutePath().normalize();
        this.baseUrl = props.storage().publicBaseUrl();
    }

    @Override
    public StoredFile store(MultipartFile file, String folder) {
        String key = folder + "/" + UUID.randomUUID() + "." + MediaTypes.extension(file.getContentType());
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("Bad path");
        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(target.getParent());
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new StoredFile(key, baseUrl + "/" + key, file.getContentType(), file.getSize());
    }

    @Override
    public void delete(String key) {
        try {
            Path p = root.resolve(key).normalize();
            if (p.startsWith(root)) Files.deleteIfExists(p);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
