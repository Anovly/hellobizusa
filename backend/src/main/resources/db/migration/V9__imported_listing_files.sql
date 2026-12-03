-- CSV files in backend/src/main/resources/data/listings/ that were imported at startup.
-- A file is imported again only if its content changes (duplicates are always skipped).
CREATE TABLE directory.imported_listing_file (
    file_name    varchar(200) PRIMARY KEY,
    checksum     varchar(64)  NOT NULL,
    imported     int          NOT NULL,
    skipped      int          NOT NULL,
    errors       int          NOT NULL,
    imported_at  timestamptz  NOT NULL DEFAULT now()
);
