package com.hellobizusa.directory.internal;

import com.hellobizusa.identity.Plan;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Per-plan limits ({@code hellobiz.directory.plan-limits} in application.yml). */
@ConfigurationProperties("hellobiz.directory")
record DirectoryProperties(Map<Plan, Limits> planLimits, long maxImageBytes, long maxVideoBytes) {
    record Limits(int photos, int videos, int coupons, int maxVideoSeconds) {}

    Limits limitsFor(Plan plan) {
        Limits l = planLimits == null ? null : planLimits.get(plan);
        return l != null ? l : new Limits(1, 0, 0, 0);
    }
}
