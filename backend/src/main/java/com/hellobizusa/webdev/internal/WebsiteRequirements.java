package com.hellobizusa.webdev.internal;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/** The brief the Business Analyst agent fills in, one conversation turn at a time. */
public record WebsiteRequirements(
    @JsonPropertyDescription("Business name") String businessName,
    @JsonPropertyDescription("What the business does, e.g. 'Mexican restaurant', 'hair salon', 'business coach'") String businessType,
    @JsonPropertyDescription("City and state, or 'online'") String location,
    @JsonPropertyDescription("NEW_WEBSITE or IMPROVE_WEBSITE") String need,
    @JsonPropertyDescription("Current website address if any") String currentWebsite,
    @JsonPropertyDescription("Main goals, e.g. more calls, online orders, bookings, credibility") List<String> goals,
    @JsonPropertyDescription("Who the customers are") String targetAudience,
    @JsonPropertyDescription("Pages wanted, e.g. Home, Menu, About, Services, Gallery, Contact") List<String> pages,
    @JsonPropertyDescription("Features wanted, e.g. online ordering, booking, contact form, store, blog, newsletter") List<String> features,
    @JsonPropertyDescription("yes / no / unknown") String hasLogo,
    @JsonPropertyDescription("yes / no / unknown: has photos they can share") String hasPhotos,
    @JsonPropertyDescription("Restaurants/shops/services: yes / no / not applicable for a menu or price list") String hasMenuOrPriceList,
    @JsonPropertyDescription("Who writes the text: owner, HelloBizUSA, or both") String contentWriting,
    @JsonPropertyDescription("Brand colors or style words") String brandStyle,
    @JsonPropertyDescription("Websites they like (examples)") List<String> examplesTheyLike,
    @JsonPropertyDescription("Domain status: owns one (which), needs one, unknown") String domain,
    @JsonPropertyDescription("Desired launch timing") String timeline,
    @JsonPropertyDescription("Package: LANDING, UP_TO_5, UP_TO_10, CUSTOM, or unknown") String packageCode,
    @JsonPropertyDescription("Contact person name") String contactName,
    @JsonPropertyDescription("Contact email") String email,
    @JsonPropertyDescription("Contact phone") String phone,
    @JsonPropertyDescription("Anything else important") String notes) {

    public String toBrief() {
        StringBuilder s = new StringBuilder("WEBSITE REQUIREMENTS (gathered by the AI business analyst)\n");
        line(s, "Business", businessName); line(s, "Type", businessType); line(s, "Location", location);
        line(s, "Need", need); line(s, "Current website", currentWebsite); list(s, "Goals", goals);
        line(s, "Audience", targetAudience); list(s, "Pages", pages); list(s, "Features", features);
        line(s, "Logo", hasLogo); line(s, "Photos", hasPhotos); line(s, "Menu / price list", hasMenuOrPriceList);
        line(s, "Content writing", contentWriting); line(s, "Brand style", brandStyle); list(s, "Examples they like", examplesTheyLike);
        line(s, "Domain", domain); line(s, "Timeline", timeline); line(s, "Package", packageCode);
        line(s, "Contact", contactName); line(s, "Email", email); line(s, "Phone", phone); line(s, "Notes", notes);
        return s.toString();
    }

    private static void line(StringBuilder s, String k, String v) { if (v != null && !v.isBlank()) s.append(k).append(": ").append(v).append('\n'); }
    private static void list(StringBuilder s, String k, List<String> v) { if (v != null && !v.isEmpty()) s.append(k).append(": ").append(String.join(", ", v)).append('\n'); }
}
