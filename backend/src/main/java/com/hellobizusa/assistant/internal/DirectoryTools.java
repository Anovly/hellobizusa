package com.hellobizusa.assistant.internal;

import com.hellobizusa.directory.DirectoryApi;
import com.hellobizusa.shared.events.Events.BusinessPublished;
import java.util.List;
import java.util.UUID;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Tool calling: the model can query live directory data (exact filters, current coupons)
 * instead of relying only on similarity search. Also exposed to external AI clients through
 * the optional MCP server.
 */
@Component
public class DirectoryTools {
    private final DirectoryApi directory;

    DirectoryTools(DirectoryApi directory) { this.directory = directory; }

    @Tool(description = "Search published HelloBizUSA listings by state, city, category, ownership directory and keyword. Returns up to 8 businesses.")
    public List<BusinessPublished> searchListings(
        @ToolParam(description = "Two-letter US state code, e.g. AZ") String state,
        @ToolParam(description = "City name, e.g. Phoenix. Empty for the whole state.", required = false) String city,
        @ToolParam(description = "Category, e.g. Restaurants, Cafés & Coffee, Bars & Breweries, Bakeries & Desserts, Shops & Retail", required = false) String category,
        @ToolParam(description = "Directory: all, women, minority or online", required = false) String directory,
        @ToolParam(description = "Keyword such as tacos, brunch, vegan, patio", required = false) String keyword) {
        return this.directory.searchPublished(state, city, category, directory, keyword, 8);
    }

    @Tool(description = "Get full details for one business, including active coupons, by its businessId.")
    public BusinessPublished getBusiness(@ToolParam(description = "The businessId (UUID)") String businessId) {
        try {
            return directory.publishedSnapshot(UUID.fromString(businessId)).orElse(null);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
