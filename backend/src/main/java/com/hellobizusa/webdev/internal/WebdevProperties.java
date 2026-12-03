package com.hellobizusa.webdev.internal;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Website packages ({@code hellobiz.webdev.packages} in application.yml).
 * "Start with this package" shows our own request form (saved in Postgres). After it is sent,
 * the visitor gets a button to pay the 50% down payment: downPaymentUrl, a Stripe Payment Link.
 * Prices and links change in configuration, not code.
 */
@ConfigurationProperties("hellobiz.webdev")
public record WebdevProperties(List<WebPackage> packages) {
    public record WebPackage(String code, String name, String pages, String priceLabel, Integer priceCents,
                             List<String> features, String downPaymentUrl,
                             boolean contactOnly, boolean popular) {}
}
