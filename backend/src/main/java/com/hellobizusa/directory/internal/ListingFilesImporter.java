package com.hellobizusa.directory.internal;

import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Loads CSV files from resources/data/listings/ at startup (see the README there).
 * Each file is imported once; if its content changes, it is imported again and only new rows are added.
 */
@Component
class ListingFilesImporter implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ListingFilesImporter.class);

    private final BulkImportService importer;
    private final JdbcClient jdbc;
    private final boolean enabled;

    ListingFilesImporter(BulkImportService importer, JdbcClient jdbc,
                         @Value("${hellobiz.directory.listing-files-on-startup:true}") boolean enabled) {
        this.importer = importer;
        this.jdbc = jdbc;
        this.enabled = enabled;
    }

    /**
     * Never lets a bad file stop the app: an exception thrown from an ApplicationRunner shuts Spring
     * Boot down right after the web server has started, which looks like a container that answers
     * once and then "just exited". A failed file is logged and retried on the next start.
     */
    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        Resource[] files;
        try {
            files = new PathMatchingResourcePatternResolver().getResources("classpath*:data/listings/*.csv");
        } catch (IOException | RuntimeException e) {
            log.error("Listing files: could not list data/listings/*.csv, skipping import", e);
            return;
        }
        Arrays.sort(files, Comparator.comparing(r -> String.valueOf(r.getFilename())));
        for (Resource file : files) {
            try {
                importFile(file);
            } catch (IOException | RuntimeException e) {
                log.error("Listing file {} failed to import; the app keeps running and will retry on the next start", file.getFilename(), e);
            }
        }
    }

    private void importFile(Resource file) throws IOException {
        {
            String name = file.getFilename();
            byte[] bytes;
            try (InputStream in = file.getInputStream()) { bytes = in.readAllBytes(); }
            String checksum = sha256(bytes);
            boolean seen = jdbc.sql("SELECT count(*) FROM directory.imported_listing_file WHERE file_name = ? AND checksum = ?")
                .params(name, checksum).query(Integer.class).single() > 0;
            if (seen) return;
            BulkImportService.ImportResult r = importer.importCsv(new ByteArrayInputStream(bytes), false);
            jdbc.sql("""
                INSERT INTO directory.imported_listing_file (file_name, checksum, imported, skipped, errors, imported_at)
                VALUES (?, ?, ?, ?, ?, now())
                ON CONFLICT (file_name) DO UPDATE SET checksum = EXCLUDED.checksum, imported = EXCLUDED.imported,
                    skipped = EXCLUDED.skipped, errors = EXCLUDED.errors, imported_at = now()""")
                .params(name, checksum, r.imported(), r.skippedDuplicates(), r.errors().size()).update();
            log.info("Listing file {}: {} imported, {} existing filled in, {} duplicates skipped, {} rows with problems", name, r.imported(), r.updated(), r.skippedDuplicates(), r.errors().size());
            r.errors().forEach(e -> log.warn("Listing file {} row {}: {}", name, e.row(), e.message()));
        }
    }

    private static String sha256(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
}
