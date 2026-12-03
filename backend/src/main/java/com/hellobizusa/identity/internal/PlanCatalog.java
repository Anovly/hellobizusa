package com.hellobizusa.identity.internal;

import com.hellobizusa.identity.Plan;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Plan names, prices and Stripe payment links ({@code hellobiz.plans} in application.yml).
 * Change prices or links there without touching code.
 */
@ConfigurationProperties("hellobiz")
record PlanCatalog(Map<Plan, PlanInfo> plans) {
    record PlanInfo(String name, String priceLabel, int monthlyPriceCents, String paymentUrl, List<String> features) {}

    PlanInfo info(Plan p) {
        PlanInfo i = plans == null ? null : plans.get(p);
        return i != null ? i : new PlanInfo(p.name(), "", 0, "", List.of());
    }
}
