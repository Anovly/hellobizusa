package com.hellobizusa.directory.internal;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin bulk import from CSV, organized by category, state and city.
 * Columns (header row required):
 * name,category,subtitle,description,address,city,state,area,phone,website,women_owned,minority_owned,tags,source_name,source_url
 * Rows are checked one by one; good rows are imported as published "Listed from public sources" listings,
 * bad rows are reported back with the reason. A row that matches an existing listing (same name + city + state)
 * fills that listing's EMPTY fields (phone, website, address, subtitle, description, area) and never overwrites
 * a value already there. Listings an owner has claimed are left alone; their owner keeps them up to date.
 */
@Service
public class BulkImportService {
    private static final List<String> REQUIRED = List.of("name", "category", "city", "state", "source_url");

    private final BusinessRepository repo;
    private final BusinessViews views;
    private final ApplicationEventPublisher events;

    BulkImportService(BusinessRepository repo, BusinessViews views, ApplicationEventPublisher events) {
        this.repo = repo;
        this.views = views;
        this.events = events;
    }

    public record RowError(int row, String message) {}
    public record ImportResult(int imported, int skippedDuplicates, List<RowError> errors, int updated) {}

    @Transactional
    public ImportResult importCsv(InputStream in, boolean dryRun) {
        List<List<String>> rows = parse(in);
        if (rows.isEmpty()) return new ImportResult(0, 0, List.of(new RowError(0, "The file is empty")), 0);
        List<String> header = rows.get(0).stream().map(h -> h.trim().toLowerCase()).toList();
        for (String r : REQUIRED) if (!header.contains(r)) return new ImportResult(0, 0, List.of(new RowError(1, "Missing column: " + r)), 0);

        Map<String, Business> existing = new HashMap<>();
        repo.findAll().forEach(b -> existing.put(key(b.getName(), b.getCity(), b.getState()), b));

        int imported = 0, dupes = 0, updated = 0;
        List<RowError> errors = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            Map<String, String> row = new HashMap<>();
            List<String> cells = rows.get(i);
            if (cells.stream().allMatch(String::isBlank)) continue;
            for (int c = 0; c < header.size(); c++) row.put(header.get(c), c < cells.size() ? cells.get(c).trim() : "");
            try {
                String k = key(row.get("name"), row.get("city"), row.get("state"));
                Business found = existing.get(k);
                if (found != null) {
                    if (found.getId() != null && fillBlanks(found, row, !dryRun)) {
                        updated++;
                        if (!dryRun) {
                            repo.save(found);
                            events.publishEvent(views.snapshot(found));
                        }
                    } else dupes++;
                    continue;
                }
                for (String r : REQUIRED) if (row.getOrDefault(r, "").isBlank()) throw new IllegalArgumentException(r + " is required");
                BusinessForm form = new BusinessForm(row.get("name"), null, null, null, null, row.get("category"),
                    blank(row.get("subtitle")), blank(row.get("description")), blank(row.get("address")), row.get("city"),
                    row.get("state"), blank(row.get("area")), blank(row.get("phone")), blank(row.get("website")), null,
                    yes(row.get("women_owned")), blank(row.get("minority_owned")), false, null, null,
                    split(row.get("tags")), List.of());
                Business b = new Business(null);
                form.applyTo(b);
                b.setSource(row.get("source_name"), row.get("source_url"));
                b.publish();
                existing.put(k, b);
                if (!dryRun) {
                    repo.save(b);
                    events.publishEvent(views.snapshot(b));
                }
                imported++;
            } catch (RuntimeException e) {
                errors.add(new RowError(i + 1, e.getMessage()));
            }
        }
        return new ImportResult(imported, dupes, errors, updated);
    }

    /**
     * Fills only empty fields of an unclaimed listing. Returns true if anything would change.
     * With apply=false (dry run) nothing is touched: the entity is managed, so any setter would be saved on commit.
     */
    private static boolean fillBlanks(Business b, Map<String, String> row, boolean apply) {
        if (b.getOwnerId() != null || b.getClaimOwnerId() != null) return false;
        boolean changed = false;
        if (empty(b.getPhone()) && !empty(row.get("phone"))) { if (apply) b.setPhone(row.get("phone")); changed = true; }
        if (empty(b.getWebsite()) && !empty(row.get("website"))) { if (apply) b.setWebsite(row.get("website")); changed = true; }
        if (empty(b.getAddress()) && !empty(row.get("address"))) { if (apply) b.setAddress(row.get("address")); changed = true; }
        if (empty(b.getSubtitle()) && !empty(row.get("subtitle"))) { if (apply) b.setSubtitle(row.get("subtitle")); changed = true; }
        if (empty(b.getDescription()) && !empty(row.get("description"))) { if (apply) b.setDescription(row.get("description")); changed = true; }
        if (empty(b.getArea()) && !empty(row.get("area"))) { if (apply) b.setArea(row.get("area")); changed = true; }
        return changed;
    }
    private static boolean empty(String s) { return s == null || s.isBlank(); }

    private static String key(String name, String city, String state) {
        return (name + "|" + city + "|" + state).toLowerCase().replaceAll("[^a-z0-9|]", "");
    }
    private static String blank(String s) { return s == null || s.isBlank() ? null : s; }
    private static boolean yes(String s) { return s != null && Arrays.asList("yes", "true", "1", "y").contains(s.trim().toLowerCase()); }
    private static List<String> split(String s) {
        return s == null || s.isBlank() ? List.of() : Arrays.stream(s.split("[;|]")).map(String::trim).filter(x -> !x.isEmpty()).limit(8).toList();
    }

    /** Minimal RFC 4180 CSV reader (quotes, escaped quotes, commas and new lines inside quotes). */
    static List<List<String>> parse(InputStream in) {
        List<List<String>> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            List<String> row = new ArrayList<>();
            StringBuilder cell = new StringBuilder();
            boolean quoted = false;
            int ch;
            while ((ch = r.read()) != -1) {
                char c = (char) ch;
                if (quoted) {
                    if (c == '"') {
                        r.mark(1);
                        int next = r.read();
                        if (next == '"') cell.append('"');
                        else { quoted = false; if (next != -1) r.reset(); }
                    } else cell.append(c);
                } else if (c == '"') quoted = true;
                else if (c == ',') { row.add(cell.toString()); cell.setLength(0); }
                else if (c == '\n') { row.add(cell.toString()); cell.setLength(0); out.add(row); row = new ArrayList<>(); }
                else if (c != '\r' && c != '﻿') cell.append(c);
            }
            if (cell.length() > 0 || !row.isEmpty()) { row.add(cell.toString()); out.add(row); }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out;
    }
}
