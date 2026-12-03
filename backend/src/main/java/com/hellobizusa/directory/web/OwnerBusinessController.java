package com.hellobizusa.directory.web;

import com.hellobizusa.directory.internal.BusinessForm;
import com.hellobizusa.directory.internal.BusinessViews;
import com.hellobizusa.directory.internal.CouponForm;
import com.hellobizusa.directory.internal.OwnerBusinessService;
import com.hellobizusa.shared.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Owner portal: my businesses, details, photos/videos, coupons, submit, claim. */
@RestController
@RequestMapping("/api/owner/businesses")
class OwnerBusinessController {
    private final OwnerBusinessService owner;

    OwnerBusinessController(OwnerBusinessService owner) { this.owner = owner; }

    @GetMapping
    List<BusinessViews.Manage> mine() { return owner.mine(CurrentUser.require()); }

    @GetMapping("/limits")
    Object limits() { return owner.limits(CurrentUser.require()); }

    @GetMapping("/{id}")
    BusinessViews.Manage get(@PathVariable UUID id) { return owner.get(CurrentUser.require(), id); }

    @PostMapping
    BusinessViews.Manage create(@Valid @RequestBody BusinessForm form) { return owner.create(CurrentUser.require(), form); }

    @PutMapping("/{id}")
    BusinessViews.Manage update(@PathVariable UUID id, @Valid @RequestBody BusinessForm form) {
        return owner.update(CurrentUser.require(), id, form);
    }

    @PostMapping("/{id}/submit")
    BusinessViews.Manage submit(@PathVariable UUID id) { return owner.submit(CurrentUser.require(), id); }

    @PostMapping(path = "/{id}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    BusinessViews.Manage upload(@PathVariable UUID id, @RequestParam("file") MultipartFile file,
                                @RequestParam(required = false) String caption,
                                @RequestParam(required = false) Integer durationSeconds) {
        return owner.uploadMedia(CurrentUser.require(), id, file, caption, durationSeconds);
    }

    @DeleteMapping("/{id}/media/{mediaId}")
    BusinessViews.Manage deleteMedia(@PathVariable UUID id, @PathVariable UUID mediaId) {
        return owner.deleteMedia(CurrentUser.require(), id, mediaId);
    }

    @PostMapping("/{id}/media/{mediaId}/cover")
    BusinessViews.Manage cover(@PathVariable UUID id, @PathVariable UUID mediaId) {
        return owner.makeCover(CurrentUser.require(), id, mediaId);
    }

    @PostMapping("/{id}/coupons")
    BusinessViews.Manage addCoupon(@PathVariable UUID id, @Valid @RequestBody CouponForm form) {
        return owner.addCoupon(CurrentUser.require(), id, form);
    }

    @PutMapping("/{id}/coupons/{couponId}")
    BusinessViews.Manage updateCoupon(@PathVariable UUID id, @PathVariable UUID couponId, @Valid @RequestBody CouponForm form) {
        return owner.updateCoupon(CurrentUser.require(), id, couponId, form);
    }

    @DeleteMapping("/{id}/coupons/{couponId}")
    BusinessViews.Manage deleteCoupon(@PathVariable UUID id, @PathVariable UUID couponId) {
        return owner.deleteCoupon(CurrentUser.require(), id, couponId);
    }

    record ClaimRequest(@Size(max = 1000) String message) {}

    /** Claim a listing our team added ("This is my business"). */
    @PostMapping("/claim/{businessId}")
    void claim(@PathVariable UUID businessId, @Valid @RequestBody ClaimRequest r) {
        owner.claim(CurrentUser.require(), businessId, r.message());
    }
}
