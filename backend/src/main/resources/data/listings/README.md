# Listing files loaded at startup

Put CSV files here (same columns as `docs/bulk-import-template.csv`), for example
`2026-12-phoenix.csv`. When the backend starts, every file it hasn't seen before is
imported, in name order, on every environment (local, staging, production).

- Duplicates (same name, city and state) are skipped, so files are safe to keep.
- If you edit a file that was already imported, only its new rows are added on the next start.
- Rows with problems are skipped and listed in the backend log (search for "Listing file").
- Turn it off with `LISTING_FILES_ON_STARTUP=false`.

For quick one-off uploads, use Admin portal > CSV import instead.
