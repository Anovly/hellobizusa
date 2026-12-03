package com.hellobizusa.shared.storage;

import org.springframework.web.multipart.MultipartFile;

/** Where uploaded photos and videos live. Local disk for development, Cloudflare R2 in production. */
public interface StorageService {

    StoredFile store(MultipartFile file, String folder);

    void delete(String key);

    record StoredFile(String key, String url, String contentType, long size) {}
}
