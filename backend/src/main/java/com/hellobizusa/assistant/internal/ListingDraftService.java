package com.hellobizusa.assistant.internal;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.hellobizusa.shared.ApiErrors;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.jsoup.JsoupDocumentReader;
import org.springframework.ai.reader.jsoup.config.JsoupDocumentReaderConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * AI Listing Builder (ETL + structured output): reads the owner's website with the Jsoup
 * document reader, then asks the model to fill a ListingDraft. The owner reviews and edits it.
 */
@Service
public class ListingDraftService {
    private static final int MAX_CHARS = 12_000;

    private final ChatClient chat;

    ListingDraftService(@Qualifier("utilityChatClient") ChatClient chat) { this.chat = chat; }

    public record ListingDraft(
        @JsonPropertyDescription("Business name as shown on the site") String name,
        @JsonPropertyDescription("One of: Restaurants, Cafés & Coffee, Bakeries & Desserts, Bars & Breweries, Markets, Shops & Retail, Home Services, Health & Beauty, Automotive, Professional, Hotels & Stays, Online coaching & courses") String category,
        @JsonPropertyDescription("Short type line, e.g. 'Mexican · Tacos'") String subtitle,
        @JsonPropertyDescription("2-3 sentence description in plain, friendly language") String description,
        @JsonPropertyDescription("Street address if shown, else null") String address,
        @JsonPropertyDescription("City if shown, else null") String city,
        @JsonPropertyDescription("Two-letter state code if shown, else null") String state,
        @JsonPropertyDescription("Phone if shown, else null") String phone,
        @JsonPropertyDescription("Opening hours in one line if shown, else null") String hours,
        @JsonPropertyDescription("Up to 5 short tags") List<String> tags,
        @JsonPropertyDescription("Up to 3 short highlights, e.g. 'Outdoor patio'") List<String> highlights) {}

    public ListingDraft draftFrom(String url) {
        URI uri = safePublicUrl(url);
        List<Document> docs = new JsoupDocumentReader(uri.toString(),
            JsoupDocumentReaderConfig.builder().selector("body").includeLinkUrls(false).build()).get();
        String all = docs.stream().map(Document::getText).collect(Collectors.joining("\n"));
        if (all.isBlank()) throw ApiErrors.badRequest("We couldn't read that website. Please fill in the form instead.");
        final String text = all.length() > MAX_CHARS ? all.substring(0, MAX_CHARS) : all;   // final: used in the lambda below
        return chat.prompt()
            .system("You extract business listing details from website text. Use only facts in the text. Use null when unknown. Never invent phone numbers or addresses.")
            .user(u -> u.text("Website: {url}\n\nWebsite text:\n{text}").param("url", uri.toString()).param("text", text))
            .call()
            .entity(ListingDraft.class);
    }

    /** Blocks requests to internal/private addresses (SSRF protection). */
    static URI safePublicUrl(String raw) {
        try {
            String withScheme = raw.trim().matches("(?i)^https?://.*") ? raw.trim() : "https://" + raw.trim();
            URI uri = URI.create(withScheme);
            if (uri.getHost() == null) throw ApiErrors.badRequest("Please enter a website address.");
            for (InetAddress a : InetAddress.getAllByName(uri.getHost())) {
                if (a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress() || a.isAnyLocalAddress() || a.isMulticastAddress())
                    throw ApiErrors.badRequest("That address is not allowed.");
            }
            return uri;
        } catch (UnknownHostException | IllegalArgumentException e) {
            throw ApiErrors.badRequest("That website address doesn't look right.");
        }
    }
}
