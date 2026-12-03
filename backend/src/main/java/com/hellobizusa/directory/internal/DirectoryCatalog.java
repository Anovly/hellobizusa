package com.hellobizusa.directory.internal;

import java.util.List;

/** Category list used by forms, search tiles and the bulk import check. */
public final class DirectoryCatalog {
    private DirectoryCatalog() {}

    public static final List<String> FOOD = List.of("Restaurants", "Cafés & Coffee", "Bakeries & Desserts", "Bars & Breweries", "Markets");

    public static final List<String> CATEGORIES = List.of(
        "Restaurants", "Cafés & Coffee", "Bakeries & Desserts", "Bars & Breweries", "Markets",
        "Shops & Retail", "Home Services", "Health & Beauty", "Automotive", "Professional",
        "Hotels & Stays", "Online coaching & courses");

    /** "Habesha-owned" = Ethiopian- and Eritrean-owned businesses. */
    public static final List<String> MINORITY_LABELS = List.of(
        "Black-owned", "Habesha-owned", "Latino-owned", "Latina-owned", "Asian-owned", "Native-owned", "Pacific Islander-owned", "Middle Eastern-owned", "Multiracial-owned");

    public static final List<String> ONLINE_TOPICS = List.of(
        "Business & Marketing", "Tech & Career", "Health & Wellness", "Life & Relationships", "Kids & Education");
}
