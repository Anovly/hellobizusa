package com.hellobizusa.identity.web;

import com.hellobizusa.identity.OwnerView;
import com.hellobizusa.identity.Plan;
import com.hellobizusa.identity.internal.IdentityService;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

/**
 * Admin: find owners and change their plan.
 * Later, a Stripe webhook (checkout.session.completed / customer.subscription.updated)
 * can call the same setPlan method so plans update automatically after payment.
 */
@RestController
@RequestMapping("/api/admin/owners")
class AdminOwnerController {
    private final IdentityService identity;

    AdminOwnerController(IdentityService identity) { this.identity = identity; }

    record PlanRequest(Plan plan) {}

    @GetMapping
    Page<OwnerView> search(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page) {
        return identity.search(q, page);
    }

    @PutMapping("/{id}/plan")
    OwnerView setPlan(@PathVariable UUID id, @RequestBody PlanRequest r) {
        return identity.setPlan(id, r.plan());
    }
}
