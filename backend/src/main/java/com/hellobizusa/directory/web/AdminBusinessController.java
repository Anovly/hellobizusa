package com.hellobizusa.directory.web;

import com.hellobizusa.directory.internal.AdminBusinessService;
import com.hellobizusa.directory.internal.BulkImportService;
import com.hellobizusa.directory.internal.BusinessForm;
import com.hellobizusa.directory.internal.BusinessViews;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Admin portal: review queue, approve/reject/suspend, edit, call list, CSV import. */
@RestController
@RequestMapping("/api/admin/businesses")
class AdminBusinessController {
    private final AdminBusinessService admin;
    private final BulkImportService importer;

    AdminBusinessController(AdminBusinessService admin, BulkImportService importer) {
        this.admin = admin;
        this.importer = importer;
    }

    @GetMapping
    Page<BusinessViews.Manage> list(@RequestParam(required = false) String status, @RequestParam(required = false) String state,
                                    @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page) {
        return admin.list(status, state, q, page);
    }

    @GetMapping("/{id}")
    BusinessViews.Manage get(@PathVariable UUID id) { return admin.get(id); }

    record AdminCreate(@Valid BusinessForm business, String sourceName, String sourceUrl, boolean publishNow) {}

    /** Admin "Add business". */
    @PostMapping
    BusinessViews.Manage create(@Valid @RequestBody AdminCreate r) {
        return admin.create(r.business(), r.sourceName(), r.sourceUrl(), r.publishNow());
    }

    @PutMapping("/{id}")
    BusinessViews.Manage update(@PathVariable UUID id, @Valid @RequestBody BusinessForm form) { return admin.update(id, form); }

    record Reason(String reason) {}

    @PostMapping("/{id}/approve")
    BusinessViews.Manage approve(@PathVariable UUID id) { return admin.approve(id); }

    @PostMapping("/{id}/reject")
    BusinessViews.Manage reject(@PathVariable UUID id, @RequestBody Reason r) { return admin.reject(id, r.reason()); }

    @PostMapping("/{id}/suspend")
    BusinessViews.Manage suspend(@PathVariable UUID id, @RequestBody Reason r) { return admin.suspend(id, r.reason()); }

    // ---- outreach call list ----
    @GetMapping("/outreach")
    Page<BusinessViews.Manage> outreach(@RequestParam(required = false) String status, @RequestParam(required = false) String state,
                                        @RequestParam(defaultValue = "0") int page) {
        return admin.outreachList(status, state, page);
    }

    record OutreachLog(String status, String note) {}

    @PostMapping("/{id}/outreach")
    BusinessViews.Manage logOutreach(@PathVariable UUID id, @RequestBody OutreachLog r) {
        return admin.logOutreach(id, r.status(), r.note());
    }

    // ---- bulk import ----
    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    BulkImportService.ImportResult importCsv(@RequestParam("file") MultipartFile file,
                                             @RequestParam(defaultValue = "true") boolean dryRun) throws IOException {
        return importer.importCsv(file.getInputStream(), dryRun);
    }
}
