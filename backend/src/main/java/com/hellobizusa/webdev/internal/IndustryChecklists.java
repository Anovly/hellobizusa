package com.hellobizusa.webdev.internal;

import java.util.List;

/**
 * What a website brief needs, by type of business. Used two ways:
 * 1) shown to visitors as "What to have ready", 2) added to the AI analyst's instructions,
 * so the agent asks for the right documents. Based on common agency discovery questionnaires
 * and industry guidance (restaurant accessibility, HIPAA for practices, contractor licensing).
 */
public final class IndustryChecklists {
    private IndustryChecklists() {}

    public record Checklist(String key, String label, List<String> pages, List<String> features,
                            List<String> documentsToCollect, List<String> complianceNotes) {}

    private static final List<String> EVERY_BUSINESS = List.of(
        "Logo files (PNG or SVG, the highest quality you have)",
        "Brand colors and fonts, if you have them",
        "Business name, address, phone, email and opening hours",
        "Short 'about us' story: why you started and what makes you different",
        "5-15 good photos (your place, team, work or products)",
        "2-3 customer reviews or testimonials you're happy to show",
        "Social media links",
        "Domain name login (or we help you buy one)");

    public static final List<Checklist> ALL = List.of(
        new Checklist("restaurant", "Restaurant, café, bakery or food truck",
            List.of("Home", "Menu", "About", "Order online / Reserve", "Catering or events", "Gallery", "Contact & hours"),
            List.of("Menu as text (not only a PDF or photo)", "Online ordering or delivery links", "Reservations", "Gift cards", "Email sign-up", "Google Maps"),
            List.of("Current menu with prices (file or photos)", "Food and interior photos", "Ordering/reservation system you use (Toast, Square, OpenTable…)", "Catering menu, if any", "Allergen or dietary notes you want shown"),
            List.of("Make the menu readable text so screen readers and Google can read it (ADA/WCAG accessibility).",
                    "Online ordering and reservation steps should work with a keyboard and screen reader.")),
        new Checklist("beauty", "Salon, spa, barber or beauty",
            List.of("Home", "Services & prices", "Book now", "Team", "Gallery", "Gift cards", "Contact"),
            List.of("Online booking (Square, Vagaro, Booksy, Fresha…)", "Service list with time and price", "Team profiles", "Before/after gallery", "Gift cards", "Specials"),
            List.of("Service menu with durations and prices", "Booking system name and link", "Photos of your work (with client permission)", "Team headshots and short bios", "Cancellation/deposit policy"),
            List.of("Get written permission before showing clients in photos.")),
        new Checklist("contractor", "Contractor or home services",
            List.of("Home", "Services", "Service areas", "Projects / Gallery", "Reviews", "About", "Free estimate"),
            List.of("Quote / estimate request form", "Click-to-call button", "Service-area pages for local search", "Project gallery", "Financing info"),
            List.of("List of services", "Cities/areas you serve", "Contractor license number(s)", "Proof of insurance/bonding you want to mention", "Before/after project photos", "Warranty details"),
            List.of("Show your license number where your state requires it; customers check licenses with the state board.")),
        new Checklist("health", "Medical, dental or health practice",
            List.of("Home", "Services / Treatments", "Providers", "New patients", "Insurance & payment", "Patient forms", "Contact & location"),
            List.of("Appointment requests or online scheduling", "Secure patient forms (HIPAA-ready tools only)", "Insurance list", "Provider bios", "Patient portal link"),
            List.of("Services/treatments list", "Provider bios, credentials and headshots", "Accepted insurance list", "Notice of Privacy Practices", "Existing patient forms", "Patient portal or scheduling system you use"),
            List.of("HIPAA: post your Notice of Privacy Practices on the site.",
                    "Forms or chat that collect health information must use HIPAA-compliant tools with a signed Business Associate Agreement; never send them to a regular email inbox.")),
        new Checklist("coach", "Coach, consultant or online courses",
            List.of("Home", "About", "Programs / Services", "Testimonials", "Free resource (lead magnet)", "Book a call", "Blog", "Contact"),
            List.of("Book-a-call scheduling", "Email sign-up with a free resource", "Course or membership platform link (e.g. Kajabi)", "Testimonials and case studies", "Payment links"),
            List.of("Your offers/programs and prices", "Your story and credentials", "Client testimonials (video is great)", "A free resource idea (checklist, guide, quiz)", "Course platform and scheduling tool you use", "Professional headshots"),
            List.of("Only share client results you have permission to publish.")),
        new Checklist("retail", "Shop, boutique or online store",
            List.of("Home", "Shop / Products", "About", "Shipping & returns", "FAQ", "Contact"),
            List.of("Online store (Shopify, Square, WooCommerce…)", "Product search and filters", "Shipping/pickup options", "Email sign-up", "Gift cards"),
            List.of("Product list with prices (spreadsheet)", "Product photos", "Shipping, returns and privacy policies", "Payment provider", "Number of products to start with"),
            List.of("Online stores need clear shipping, return and privacy policies.")),
        new Checklist("professional", "Professional services (legal, accounting, real estate, insurance)",
            List.of("Home", "Services / Practice areas", "Team", "Resources", "Testimonials", "Free consultation", "Contact"),
            List.of("Consultation booking", "Secure document upload or client portal", "Resource articles", "Team bios"),
            List.of("Services or practice areas", "Licenses, certifications and memberships", "Team bios and headshots", "Client portal/tools you use", "Required disclaimers"),
            List.of("Some professions require specific disclaimers or license details on the website; check your licensing board's rules.")),
        new Checklist("fitness", "Gym, studio or fitness",
            List.of("Home", "Classes / Schedule", "Memberships & prices", "Trainers", "Free trial", "Contact"),
            List.of("Class schedule and booking (Mindbody, Glofox…)", "Membership sign-up", "Free trial form", "Trainer profiles"),
            List.of("Class schedule", "Membership options and prices", "Trainer bios and photos", "Booking system name", "Waiver if signing up online"),
            List.of()),
        new Checklist("auto", "Auto repair or car services",
            List.of("Home", "Services", "Book service", "Reviews", "About", "Contact & hours"),
            List.of("Service appointment requests", "Click-to-call", "Coupons/specials", "Map and hours"),
            List.of("Service list", "Certifications (e.g. ASE)", "Shop photos", "Warranty details", "Current specials"),
            List.of()),
        new Checklist("nonprofit", "Nonprofit, church or community group",
            List.of("Home", "About / Mission", "Programs", "Events", "Get involved / Volunteer", "Donate", "Contact"),
            List.of("Online donations", "Event calendar", "Volunteer sign-up", "Newsletter sign-up"),
            List.of("Mission statement", "Programs and events", "Donation platform", "Photos from events", "501(c)(3) details if applicable"),
            List.of()));

    public static String everyBusiness() { return String.join("; ", EVERY_BUSINESS); }
    public static List<String> everyBusinessList() { return EVERY_BUSINESS; }

    /** Plain-text version added to the analyst's system prompt. */
    public static String asPromptText() {
        StringBuilder s = new StringBuilder("\nRequirements playbook (ask about what applies, one question at a time):\n");
        s.append("- Every business: ").append(everyBusiness()).append('\n');
        for (Checklist c : ALL) {
            s.append("- ").append(c.label()).append(": pages ").append(String.join(", ", c.pages()))
             .append(". Features: ").append(String.join(", ", c.features()))
             .append(". Ask them to share: ").append(String.join(", ", c.documentsToCollect())).append('.');
            if (!c.complianceNotes().isEmpty()) s.append(" Note: ").append(String.join(" ", c.complianceNotes()));
            s.append('\n');
        }
        return s.toString();
    }
}
