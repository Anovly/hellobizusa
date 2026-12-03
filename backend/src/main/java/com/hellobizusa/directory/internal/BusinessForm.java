package com.hellobizusa.directory.internal;

import jakarta.validation.constraints.*;
import java.util.List;
import org.hibernate.validator.constraints.URL;

/** Fields an owner (or admin) can edit. Registration fields are required before submitting for review. */
public record BusinessForm(
    @NotBlank @Size(max = 140) String name,
    @Size(max = 160) String legalName,
    @Size(max = 40) String registrationState,
    @Size(max = 60) String registrationNumber,
    @Size(max = 60) String entityType,
    @NotBlank String category,
    @Size(max = 120) String subtitle,
    @Size(max = 2000) String description,
    @Size(max = 200) String address,
    @NotBlank @Size(max = 80) String city,
    @NotBlank @Pattern(regexp = "[A-Za-z]{2}") String state,
    @Size(max = 80) String area,
    @Pattern(regexp = "^$|[0-9()+\\-. ]{7,20}", message = "Enter a valid phone number") String phone,
    @URL(message = "Enter a full web address, e.g. https://example.com") @Size(max = 250) String website,
    @Size(max = 300) String hours,
    boolean womenOwned,
    @Size(max = 40) String minorityOwned,
    boolean online,
    @Size(max = 40) String topic,
    @Size(max = 160) String ownerNote,
    @Size(max = 8) List<@Size(max = 30) String> tags,
    @Size(max = 6) List<@Size(max = 80) String> highlights) {

    void applyTo(Business b) {
        if (!DirectoryCatalog.CATEGORIES.contains(category)) throw new IllegalArgumentException("Unknown category: " + category);
        if (minorityOwned != null && !minorityOwned.isBlank() && !DirectoryCatalog.MINORITY_LABELS.contains(minorityOwned))
            throw new IllegalArgumentException("Unknown ownership label: " + minorityOwned);
        b.setName(name.trim());
        b.setLegalName(trim(legalName));
        b.setRegistrationState(trim(registrationState));
        b.setRegistrationNumber(trim(registrationNumber));
        b.setEntityType(trim(entityType));
        b.setCategory(category);
        b.setSubtitle(trim(subtitle));
        b.setDescription(trim(description));
        b.setAddress(trim(address));
        b.setCity(city.trim());
        b.setState(state.toUpperCase());
        b.setArea(trim(area));
        b.setPhone(trim(phone));
        b.setWebsite(trim(website));
        b.setHours(trim(hours));
        b.setWomenOwned(womenOwned);
        b.setMinorityOwned(trim(minorityOwned));
        b.setOnline(online);
        b.setTopic(trim(topic));
        b.setOwnerNote(trim(ownerNote));
        b.setTags(tags);
        b.setHighlights(highlights);
    }

    private static String trim(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
