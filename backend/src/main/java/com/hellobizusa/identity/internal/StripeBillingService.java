package com.hellobizusa.identity.internal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hellobizusa.identity.Plan;
import com.hellobizusa.shared.ApiErrors;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stripe webhook: switches an owner's plan automatically after they pay, and back to Free when the
 * subscription ends. No Stripe SDK needed; the signature is checked the way Stripe documents it
 * (HMAC-SHA256 of timestamp + dot + body with the endpoint signing secret, STRIPE_WEBHOOK_SECRET).
 *
 * Which owner? 1) client_reference_id (the website adds the signed-in owner's id to the payment link),
 * 2) otherwise the email the customer typed on the Stripe page.
 * Which plan? The price before discounts (amount_subtotal) matched against hellobiz.plans monthly prices.
 */
@Service
public class StripeBillingService {
    private static final Logger log = LoggerFactory.getLogger(StripeBillingService.class);
    private static final long TOLERANCE_SECONDS = 300;

    private final OwnerAccountRepository owners;
    private final StripeEventRepository events;
    private final PlanCatalog catalog;
    private final ObjectMapper json;
    private final String secret;

    StripeBillingService(OwnerAccountRepository owners, StripeEventRepository events, PlanCatalog catalog,
                         ObjectMapper json, @Value("${hellobiz.stripe.webhook-secret:}") String secret) {
        this.owners = owners; this.events = events; this.catalog = catalog; this.json = json;
        this.secret = secret == null ? "" : secret.trim();
    }

    /** Checks the Stripe-Signature header, then handles the event. Returns a short result for the log. */
    @Transactional
    public String handle(String payload, String signatureHeader) {
        if (secret.isEmpty()) throw ApiErrors.unavailable("Stripe webhook is not set up (STRIPE_WEBHOOK_SECRET).");
        if (!validSignature(payload, signatureHeader, Instant.now().getEpochSecond()))
            throw ApiErrors.badRequest("Invalid Stripe signature.");
        JsonNode event;
        try { event = json.readTree(payload); } catch (Exception e) { throw ApiErrors.badRequest("Invalid JSON."); }
        String id = event.path("id").asText("");
        String type = event.path("type").asText("");
        if (id.isEmpty()) throw ApiErrors.badRequest("Missing event id.");
        if (events.existsById(id)) return "already handled";
        JsonNode obj = event.path("data").path("object");
        Result r = switch (type) {
            case "checkout.session.completed" -> paid(obj);
            case "customer.subscription.deleted" -> ended(obj.path("id").asText(""));
            case "customer.subscription.updated" -> {
                String status = obj.path("status").asText("");
                yield status.equals("canceled") || status.equals("unpaid") || status.equals("incomplete_expired")
                    ? ended(obj.path("id").asText("")) : new Result(null, "subscription " + status + ", no change");
            }
            default -> new Result(null, "ignored");
        };
        events.save(new StripeEvent(id, type, r.ownerId(), r.message()));
        log.info("Stripe {} {}: {}", type, id, r.message());
        return r.message();
    }

    record Result(UUID ownerId, String message) {}

    private Result paid(JsonNode s) {
        if (!"paid".equals(s.path("payment_status").asText()) && !"no_payment_required".equals(s.path("payment_status").asText()))
            return new Result(null, "not paid yet");
        if (!"subscription".equals(s.path("mode").asText()))
            return new Result(null, "one-time payment (website deposit), no plan change");
        long cents = s.path("amount_subtotal").asLong(-1);
        Plan plan = planFor(cents);
        if (plan == null) return new Result(null, "no plan costs " + cents + " cents");
        Optional<OwnerAccount> acc = ownerFor(s.path("client_reference_id").asText(""),
            s.path("customer_details").path("email").asText(s.path("customer_email").asText("")));
        if (acc.isEmpty()) return new Result(null, "paid for " + plan + " but no account matches; set the plan in Admin > Owners");
        OwnerAccount a = acc.get();
        a.paidFor(plan, s.path("customer").asText(""), s.path("subscription").asText(""));
        return new Result(a.getId(), "plan set to " + plan);
    }

    private Result ended(String subscriptionId) {
        if (subscriptionId.isBlank()) return new Result(null, "no subscription id");
        return owners.findByStripeSubscriptionId(subscriptionId)
            .map(a -> { a.subscriptionEnded(); return new Result(a.getId(), "subscription ended, plan set to FREE"); })
            .orElse(new Result(null, "subscription ended; not the owner's current subscription, no change"));
    }

    Plan planFor(long subtotalCents) {
        if (subtotalCents <= 0) return null;
        for (Plan p : Plan.values())
            if (p.isPaid() && catalog.info(p).monthlyPriceCents() == subtotalCents) return p;
        return null;
    }

    private Optional<OwnerAccount> ownerFor(String clientReferenceId, String email) {
        if (!clientReferenceId.isBlank()) {
            try {
                Optional<OwnerAccount> byId = owners.findById(UUID.fromString(clientReferenceId));
                if (byId.isPresent()) return byId;
            } catch (IllegalArgumentException ignored) { /* not one of our ids */ }
        }
        return email.isBlank() ? Optional.empty() : owners.findByEmailIgnoreCase(email.trim());
    }

    // Stripe-Signature header looks like t=1700000000,v1=hex,v1=hex (several v1 values while a secret is rolled).
    // A line comment on purpose: quotes and commas in Javadoc break Spring Modulith's documentation parser.
    boolean validSignature(String payload, String header, long nowEpochSeconds) {
        if (header == null || header.isBlank() || payload == null) return false;
        long t = -1;
        java.util.List<String> sigs = new java.util.ArrayList<>();
        for (String part : header.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length != 2) continue;
            if (kv[0].equals("t")) { try { t = Long.parseLong(kv[1]); } catch (NumberFormatException e) { return false; } }
            else if (kv[0].equals("v1")) sigs.add(kv[1]);
        }
        if (t < 0 || sigs.isEmpty() || Math.abs(nowEpochSeconds - t) > TOLERANCE_SECONDS) return false;
        byte[] expected = hmac(t + "." + payload);
        for (String sig : sigs) {
            try { if (MessageDigest.isEqual(expected, HexFormat.of().parseHex(sig))) return true; }
            catch (IllegalArgumentException ignored) { /* not hex */ }
        }
        return false;
    }

    byte[] hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
}
