package com.hellobizusa.identity.web;

import com.hellobizusa.identity.internal.StripeBillingService;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

/** Stripe calls this after a payment or a cancellation. Public, but every call must carry a valid Stripe signature. */
@RestController
class StripeWebhookController {
    private final StripeBillingService billing;

    StripeWebhookController(StripeBillingService billing) { this.billing = billing; }

    // Raw bytes, decoded as UTF-8 ourselves: the signature is over the exact body Stripe sent.
    @PostMapping("/api/stripe/webhook")
    Map<String, String> webhook(@RequestBody byte[] body,
                                @RequestHeader(value = "Stripe-Signature", required = false) String signature) {
        return Map.of("result", billing.handle(new String(body, StandardCharsets.UTF_8), signature));
    }
}
