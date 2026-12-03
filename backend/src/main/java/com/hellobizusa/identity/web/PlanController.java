package com.hellobizusa.identity.web;

import com.hellobizusa.identity.Plan;
import com.hellobizusa.identity.internal.PlanChangeService;
import com.hellobizusa.shared.CurrentUser;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
class PlanController {
    private final PlanChangeService plans;

    PlanController(PlanChangeService plans) { this.plans = plans; }

    record ChangeRequest(Plan plan) {}

    /** Public list of plans (pricing page). Marks the caller's current plan when signed in. */
    @GetMapping("/api/plans")
    List<PlanChangeService.PlanOption> list() {
        return plans.options(CurrentUser.id().orElse(null));
    }

    /** Owner switches plan (needs fresh email + phone codes). */
    @PostMapping("/api/owner/plan-change")
    PlanChangeService.PlanChangeResult change(@RequestBody ChangeRequest r) {
        return plans.requestChange(CurrentUser.require(), r.plan());
    }
}
