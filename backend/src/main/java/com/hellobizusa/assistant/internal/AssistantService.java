package com.hellobizusa.assistant.internal;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hellobizusa.directory.DirectoryApi;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/** "Ask AI": answers about local businesses, remembers the conversation, returns structured results. */
@Service
public class AssistantService {
    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);
    private static final Map<String, String> STATE_NAMES = Map.ofEntries(
        Map.entry("AZ", "Arizona"), Map.entry("TX", "Texas"), Map.entry("CO", "Colorado"), Map.entry("DC", "Washington, DC"),
        Map.entry("GA", "Georgia"), Map.entry("NY", "New York"), Map.entry("WA", "Washington"), Map.entry("CA", "California"),
        Map.entry("FL", "Florida"), Map.entry("IL", "Illinois"));

    private final ChatClient chat;
    private final ChatMemory memory;
    private final DirectoryTools tools;
    private final DirectoryApi directory;
    private final ObjectMapper json;
    private final MeterRegistry meters;

    AssistantService(@Qualifier("chatClient") ChatClient chat, ChatMemory memory, DirectoryTools tools,
                     DirectoryApi directory, ObjectMapper json, MeterRegistry meters) {
        this.chat = chat;
        this.memory = memory;
        this.tools = tools;
        this.directory = directory;
        this.json = json;
        this.meters = meters;
    }

    public record RecommendationView(UUID id, String name, String category, String city, String state, String why) {}
    public record Reply(String conversationId, String reply, List<RecommendationView> recommendations, List<String> followUps) {}
    public record HistoryItem(String role, String text) {}

    public Reply ask(String conversationId, String message, String state, String city) {
        String st = state == null || !state.matches("[A-Za-z]{2}") ? "AZ" : state.toUpperCase();
        String filter = "state == '" + st + "' || online == true";   // RAG only searches this state + online listings
        Timer.Sample sample = Timer.start(meters);
        String outcome = "ok";
        try {
            BusinessAnswer answer = chat.prompt()
                .user(message)
                .tools(tools)
                .advisors(a -> a
                    .param(ChatMemory.CONVERSATION_ID, conversationId)
                    .param(QuestionAnswerAdvisor.FILTER_EXPRESSION, filter)
                    .param(HelloBizPromptAdvisor.STATE, st)
                    .param(HelloBizPromptAdvisor.STATE_NAME, STATE_NAMES.getOrDefault(st, st))
                    .param(HelloBizPromptAdvisor.CITY, city == null ? "" : city))
                .call()
                .entity(BusinessAnswer.class);
            return toReply(conversationId, answer);
        } catch (RuntimeException e) {
            outcome = "error";
            log.warn("Assistant call failed, answering from a directory search instead: {}", e.getMessage());
            return fallback(conversationId, message, st, city);
        } finally {
            sample.stop(meters.timer("hellobiz.assistant.requests", "outcome", outcome, "state", st));
        }
    }

    /** Lets the chat widget show the earlier conversation after a page refresh. */
    public List<HistoryItem> history(String conversationId) {
        List<HistoryItem> out = new ArrayList<>();
        for (Message m : memory.get(conversationId)) {
            if (m.getMessageType() == MessageType.USER) out.add(new HistoryItem("user", m.getText()));
            else if (m.getMessageType() == MessageType.ASSISTANT) out.add(new HistoryItem("assistant", readableAssistantText(m.getText())));
        }
        return out;
    }

    public void forget(String conversationId) {
        memory.clear(conversationId);
    }

    /** Assistant turns are stored as JSON (structured output); show only the reply text. */
    private String readableAssistantText(String raw) {
        try {
            String cleaned = raw.trim();
            if (cleaned.startsWith("```")) cleaned = cleaned.replaceAll("^```(json)?", "").replaceAll("```$", "").trim();
            BusinessAnswer a = json.readValue(cleaned, BusinessAnswer.class);
            return a.reply() == null ? raw : a.reply();
        } catch (Exception e) {
            return raw;
        }
    }

    /** Keeps only recommendations that point to real, published listings (no made-up businesses). */
    private Reply toReply(String conversationId, BusinessAnswer a) {
        List<RecommendationView> recs = new ArrayList<>();
        if (a.recommendations() != null) {
            for (BusinessAnswer.Recommendation r : a.recommendations()) {
                try {
                    directory.find(UUID.fromString(r.businessId()))
                        .filter(DirectoryApi.BusinessRef::published)
                        .ifPresent(b -> recs.add(new RecommendationView(b.id(), b.name(), b.category(), b.city(), b.state(), r.why())));
                } catch (IllegalArgumentException ignored) {
                    // not a UUID: the model invented it, drop it
                }
            }
        }
        List<String> follow = a.followUpQuestions() == null ? List.of() : a.followUpQuestions().stream().limit(3).toList();
        return new Reply(conversationId, a.reply(), recs, follow);
    }

    // ---------------------------------------------------------------------------------------------
    // Fallback when the AI provider is down (bad key, no credits, rate limit): still give a useful,
    // honest answer by searching the directory with the words in the question.
    // ---------------------------------------------------------------------------------------------
    private static final Map<String, String> CATEGORY_WORDS = Map.ofEntries(
        Map.entry("restaurant", "Restaurants"), Map.entry("food", "Restaurants"), Map.entry("eat", "Restaurants"),
        Map.entry("lunch", "Restaurants"), Map.entry("dinner", "Restaurants"), Map.entry("brunch", "Restaurants"),
        Map.entry("breakfast", "Restaurants"),
        Map.entry("coffee", "Cafés & Coffee"), Map.entry("cafe", "Cafés & Coffee"), Map.entry("café", "Cafés & Coffee"), Map.entry("tea", "Cafés & Coffee"),
        Map.entry("bakery", "Bakeries & Desserts"), Map.entry("cake", "Bakeries & Desserts"), Map.entry("cakes", "Bakeries & Desserts"),
        Map.entry("dessert", "Bakeries & Desserts"), Map.entry("desserts", "Bakeries & Desserts"), Map.entry("cupcakes", "Bakeries & Desserts"),
        Map.entry("bar", "Bars & Breweries"), Map.entry("bars", "Bars & Breweries"), Map.entry("brewery", "Bars & Breweries"), Map.entry("beer", "Bars & Breweries"),
        Map.entry("market", "Markets"), Map.entry("grocery", "Markets"), Map.entry("groceries", "Markets"), Map.entry("spices", "Markets"),
        Map.entry("shop", "Shops & Retail"), Map.entry("store", "Shops & Retail"), Map.entry("boutique", "Shops & Retail"), Map.entry("clothing", "Shops & Retail"),
        Map.entry("plumber", "Home Services"), Map.entry("plumbing", "Home Services"), Map.entry("hvac", "Home Services"),
        Map.entry("electrician", "Home Services"), Map.entry("cleaning", "Home Services"), Map.entry("handyman", "Home Services"),
        Map.entry("hair", "Health & Beauty"), Map.entry("salon", "Health & Beauty"), Map.entry("barber", "Health & Beauty"),
        Map.entry("barbershop", "Health & Beauty"), Map.entry("braids", "Health & Beauty"), Map.entry("nails", "Health & Beauty"),
        Map.entry("spa", "Health & Beauty"), Map.entry("beauty", "Health & Beauty"), Map.entry("clinic", "Health & Beauty"),
        Map.entry("auto", "Automotive"), Map.entry("car", "Automotive"), Map.entry("mechanic", "Automotive"), Map.entry("tires", "Automotive"),
        Map.entry("hotel", "Hotels & Stays"), Map.entry("stay", "Hotels & Stays"), Map.entry("lodging", "Hotels & Stays"),
        Map.entry("lawyer", "Professional"), Map.entry("accountant", "Professional"), Map.entry("insurance", "Professional"), Map.entry("tax", "Professional"));
    private static final java.util.Set<String> STOP = java.util.Set.of(
        "a", "an", "the", "in", "near", "me", "my", "around", "for", "of", "to", "and", "or", "with", "best", "good", "great", "find",
        "any", "some", "is", "are", "there", "where", "can", "i", "get", "want", "looking", "need", "please", "show", "what", "who",
        "owned", "business", "businesses", "place", "places", "open", "now", "today", "tonight", "local", "cheap", "nice", "town", "city");

    private Reply fallback(String conversationId, String message, String st, String city) {
        String q = message == null ? "" : message.toLowerCase(java.util.Locale.ROOT);
        if (q.matches(".*\\b(price|prices|pricing|plan|plans|cost|costs|subscription|subscribe|package|packages|featured|verified|coupon|coupons|website|marketing|claim|portal)\\b.*")
                && !q.matches(".*\\b(restaurant|food|salon|hair|cafe|coffee|shop|store|auto|mechanic|bakery|market)\\b.*")) {
            return new Reply(conversationId,
                "Listing your business and using the owner portal are free. Paid directory plans: Verified $19/mo, Featured $49/mo, "
                    + "Featured Pro $99/mo (more photos, coupons, videos). Websites start at $997, and AI marketing plans at $99/mo. "
                    + "Tap the (i) next to any feature on the Pricing page to see what it includes, or ask us on the Contact page.",
                List.of(), List.of("What does the Featured plan include?", "How do I claim my business?", "Website packages"));
        }
        String dir = q.contains("women") || q.contains("woman") || q.contains("female") ? "women"
            : q.matches(".*\\b(black|habesha|eritrean|latino|latina|hispanic|asian|native|minority|diverse)\\b.*") ? "minority" : "all";
        String category = null;
        List<String> words = new ArrayList<>();
        for (String w : q.split("[^\\p{L}0-9'-]+")) {
            if (w.isBlank()) continue;
            if (category == null && CATEGORY_WORDS.containsKey(w)) { category = CATEGORY_WORDS.get(w); continue; }
            if (w.length() < 3 || STOP.contains(w) || CATEGORY_WORDS.containsKey(w) || w.matches("(black|habesha|women|woman|minority|diverse)")) continue;
            if (city != null && w.equalsIgnoreCase(city)) continue;
            words.add(w);
        }
        words.sort((a, b) -> b.length() - a.length());   // most specific word first ("ethiopian" before "spot")
        String place = city == null || city.isBlank() ? STATE_NAMES.getOrDefault(st, st) : city;

        List<com.hellobizusa.shared.events.Events.BusinessPublished> found = List.of();
        String used = null;
        for (String c : city == null || city.isBlank() ? new String[] { null } : new String[] { city, null }) {
            for (String w : words) {
                found = directory.searchPublished(st, c, category, dir, w, 6);
                if (!found.isEmpty()) { used = w; break; }
            }
            if (found.isEmpty() && (category != null || !"all".equals(dir))) found = directory.searchPublished(st, c, category, dir, null, 6);
            if (!found.isEmpty()) { if (c == null && city != null && !city.isBlank()) place = STATE_NAMES.getOrDefault(st, st); break; }
        }

        String kind = category == null ? "local businesses" : category.toLowerCase(java.util.Locale.ROOT);
        if ("women".equals(dir)) kind = "women-owned " + kind;
        else if ("minority".equals(dir)) kind = "diverse-owned " + kind;
        List<String> follow = List.of("Ethiopian restaurants", "Hair salons", "Women-owned businesses");
        if (found.isEmpty()) {
            return new Reply(conversationId,
                "I couldn't find a match for that in " + place + " yet. Try a type of business, like \"Ethiopian restaurant\", \"hair salon\" "
                    + "or \"auto repair\", or browse the directory. Know a great place? You can add it for free.",
                List.of(), follow);
        }
        List<RecommendationView> recs = found.stream().map(b -> new RecommendationView(b.businessId(), b.name(), b.category(), b.city(), b.state(),
            b.subtitle() != null && !b.subtitle().isBlank() ? b.subtitle() + (b.area() != null && !b.area().isBlank() ? " · " + b.area() : "")
                : b.description())).toList();
        String reply = "Here are " + kind + " in " + place + (used != null ? " that match \"" + used + "\"" : "") + ". "
            + "Tap one to see the address, phone and directions.";
        return new Reply(conversationId, reply, recs, follow);
    }
}
