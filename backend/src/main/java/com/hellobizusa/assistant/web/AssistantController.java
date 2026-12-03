package com.hellobizusa.assistant.web;

import com.hellobizusa.assistant.internal.AssistantService;
import com.hellobizusa.assistant.internal.BusinessKnowledgeIndexer;
import com.hellobizusa.assistant.internal.ListingDraftService;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.ClientInfo;
import com.hellobizusa.shared.CurrentUser;
import com.hellobizusa.shared.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
class AssistantController {
    private static final String CONVERSATION_ID = "[A-Za-z0-9-]{16,64}";

    private final AssistantService assistant;
    private final ListingDraftService drafts;
    private final BusinessKnowledgeIndexer indexer;
    private final RateLimiter limiter;

    AssistantController(AssistantService assistant, ListingDraftService drafts, BusinessKnowledgeIndexer indexer, RateLimiter limiter) {
        this.assistant = assistant;
        this.drafts = drafts;
        this.indexer = indexer;
        this.limiter = limiter;
    }

    record ChatRequest(@NotBlank String conversationId, @NotBlank @Size(max = 800) String message, String state, String city) {}

    /** conversationId is a random id the browser keeps, so the chat remembers the visitor across visits. */
    @PostMapping("/api/chat")
    AssistantService.Reply chat(@Valid @RequestBody ChatRequest r, HttpServletRequest http) {
        if (!r.conversationId().matches(CONVERSATION_ID)) throw ApiErrors.badRequest("Bad conversation id");
        limiter.check("chat:" + ClientInfo.ip(http), 30, 600);
        return assistant.ask("web-" + r.conversationId(), r.message().strip(), r.state(), r.city());
    }

    @GetMapping("/api/chat/{conversationId}/history")
    List<AssistantService.HistoryItem> history(@PathVariable String conversationId) {
        if (!conversationId.matches(CONVERSATION_ID)) throw ApiErrors.badRequest("Bad conversation id");
        return assistant.history("web-" + conversationId);
    }

    @DeleteMapping("/api/chat/{conversationId}")
    void forget(@PathVariable String conversationId) {
        if (!conversationId.matches(CONVERSATION_ID)) throw ApiErrors.badRequest("Bad conversation id");
        assistant.forget("web-" + conversationId);
    }

    record DraftRequest(@NotBlank @Size(max = 300) String url) {}

    /** AI Listing Builder for signed-in owners. */
    @PostMapping("/api/owner/listing-draft")
    ListingDraftService.ListingDraft draft(@Valid @RequestBody DraftRequest r) {
        limiter.check("draft:" + CurrentUser.require(), 10, 3600);
        return drafts.draftFrom(r.url());
    }

    @PostMapping("/api/admin/assistant/reindex")
    Map<String, Integer> reindex() {
        return Map.of("indexed", indexer.reindexAll());
    }
}
