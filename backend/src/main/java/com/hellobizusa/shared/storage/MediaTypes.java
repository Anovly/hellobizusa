package com.hellobizusa.shared.storage;

import java.util.Map;

/** Allowed upload types and their file extensions. Anything else is rejected. */
public final class MediaTypes {
    private MediaTypes() {}

    public static final Map<String, String> IMAGES = Map.of(
        "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");
    public static final Map<String, String> VIDEOS = Map.of(
        "video/mp4", "mp4", "video/webm", "webm", "video/quicktime", "mov");

    /** Documents accepted in the website intake chat (menus, price lists, brand guides). */
    public static final Map<String, String> DOCUMENTS = Map.of("application/pdf", "pdf");

    public static String extension(String contentType) {
        String ext = IMAGES.getOrDefault(contentType, VIDEOS.getOrDefault(contentType, DOCUMENTS.get(contentType)));
        if (ext == null) throw new IllegalArgumentException("Unsupported file type: " + contentType);
        return ext;
    }
}
