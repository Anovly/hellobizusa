package com.hellobizusa.identity.internal;

import com.hellobizusa.identity.OwnerView;
import com.hellobizusa.identity.Plan;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.events.Events.PlanChangeApproved;
import com.hellobizusa.shared.events.Events.PlanChangeRequested;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;

/** Owners switch plans through a portal request; admins approve once payment is confirmed. */
@Service
public class PlanChangeService {
    private final IdentityService identity;
    private final PlanCatalog catalog;
    private final ApplicationEventPublisher events;

    PlanChangeService(IdentityService identity, PlanCatalog catalog, ApplicationEventPublisher events) {
        this.identity = identity;
        this.catalog = catalog;
        this.events = events;
    }

    public record PlanOption(Plan plan, String name, String priceLabel, int monthlyPriceCents, List<String> features, boolean current) {}

    public record PlanChangeResult(Plan from, Plan to, boolean upgrade, String paymentUrl, String message) {}

    public List<PlanOption> options(UUID ownerIdOrNull) {
        Plan current = ownerIdOrNull == null ? null : identity.planOf(ownerIdOrNull);
        return Arrays.stream(Plan.values()).map(p -> {
            PlanCatalog.PlanInfo i = catalog.info(p);
            return new PlanOption(p, i.name(), i.priceLabel(), i.monthlyPriceCents(), i.features(), p == current);
        }).toList();
    }

    public PlanChangeResult requestChange(UUID ownerId, Plan to) {
        identity.requireRecentVerification(ownerId);
        OwnerView me = identity.me(ownerId);
        if (me.plan() == to) throw ApiErrors.badRequest("You are already on this plan.");
        boolean upgrade = to.ordinal() > me.plan().ordinal();
        String pay = upgrade ? catalog.info(to).paymentUrl() : "";
        events.publishEvent(new PlanChangeRequested(ownerId, me.email(), me.fullName(), me.plan().name(), to.name(), pay));
        String msg = upgrade
            ? "Your request is in. Complete the payment and we'll switch your plan right away."
            : "Your request is in. The change takes effect at the end of your current billing period.";
        return new PlanChangeResult(me.plan(), to, upgrade, pay, msg);
    }

    /** Applied when an admin completes the plan-change request in the portal. */
    @ApplicationModuleListener
    void on(PlanChangeApproved e) {
        identity.setPlan(e.ownerId(), Plan.valueOf(e.toPlan()));
    }
}
