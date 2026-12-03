package com.hellobizusa.webdev.internal;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.storage.MediaTypes;
import com.hellobizusa.shared.storage.StorageService;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * AI Business Analyst for website projects. Interviews the visitor one question at a time,
 * adapts questions to the type of business, keeps the conversation in JDBC chat memory, and
 * returns the requirements gathered so far as structured output. When ready, the brief becomes
 * a numbered website request for the team.
 */
@Service
public class WebsiteIntakeService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(WebsiteIntakeService.class);
    private final ChatClient chat;
    private final ChatMemory memory;
    private final IntakeSessionRepository sessions;
    private final WebdevService webdev;
    private final StorageService storage;
    private final ObjectMapper json;

    WebsiteIntakeService(ChatClient.Builder builder, ChatMemory memory, IntakeSessionRepository sessions, WebdevService webdev,
                         StorageService storage, ObjectMapper json,
                         @Value("classpath:/prompts/website-analyst-system.st") Resource systemPrompt) {
        this.memory = memory;
        this.chat = builder.defaultSystem(read(systemPrompt) + IndustryChecklists.asPromptText())
            .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build())
            .build();
        this.sessions = sessions;
        this.webdev = webdev;
        this.storage = storage;
        this.json = json;
    }

    /** One analyst turn (structured output). */
    public record IntakeTurn(
        @JsonPropertyDescription("Your reply: acknowledge briefly, then ask ONE clear next question (or summarize when done).") String reply,
        @JsonPropertyDescription("Up to 4 short tap-to-answer suggestions for the visitor") List<String> quickReplies,
        @JsonPropertyDescription("Everything gathered so far, including earlier turns") WebsiteRequirements requirements,
        @JsonPropertyDescription("0-100: how complete the brief is") int completeness,
        @JsonPropertyDescription("true when business, type, need, pages, contact name and email are known") boolean readyToSubmit,
        @JsonPropertyDescription("true when it would help to ask for photos, logo or a menu/price list upload now") boolean askForUploads) {}

    public record SubmitResult(UUID websiteRequestId, String message) {}

    @Transactional
    public IntakeTurn chat(String sessionId, String message) {
        IntakeSession s = sessions.findById(sessionId).orElseGet(() -> sessions.save(new IntakeSession(sessionId)));
        String files = s.getAttachments().isBlank() ? "none yet" : s.getAttachments().replace("\n", ", ");
        IntakeTurn turn;
        try {
            turn = chat.prompt()
                .user(u -> u.text("{message}\n\n[Files uploaded so far: {files}]").param("message", message).param("files", files))
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "ba-" + sessionId))
                .call()
                .entity(IntakeTurn.class);
        } catch (RuntimeException e) {
            // Usually the AI provider: bad or missing OPENAI_API_KEY, no credits, or a rate limit.
            log.warn("Business analyst call failed: {}", e.getMessage());
            throw ApiErrors.unavailable("Our AI business analyst is unavailable right now. Please try again in a few minutes, or use the contact form.");
        }
        if (turn == null) throw ApiErrors.unavailable("Our AI business analyst didn't answer. Please try again.");
        try {
            s.setRequirementsJson(json.writeValueAsString(turn.requirements()), Math.max(0, Math.min(100, turn.completeness())));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return turn;
    }

    /** Photos, logo or a menu PDF shared during the interview. */
    @Transactional
    public List<String> upload(String sessionId, MultipartFile file) {
        IntakeSession s = sessions.findById(sessionId).orElseGet(() -> sessions.save(new IntakeSession(sessionId)));
        String type = file.getContentType() == null ? "" : file.getContentType();
        if (!MediaTypes.IMAGES.containsKey(type) && !MediaTypes.DOCUMENTS.containsKey(type))
            throw ApiErrors.badRequest("Please upload photos (JPG, PNG, WebP) or a PDF (menu, price list).");
        if (file.getSize() > 10_000_000) throw ApiErrors.badRequest("Files can be up to 10 MB.");
        if (s.attachmentCount() >= 15) throw ApiErrors.badRequest("You can share up to 15 files here. Send more after we contact you.");
        StorageService.StoredFile f = storage.store(file, "website-intake/" + sessionId);
        s.addAttachment(f.url());
        return Arrays.asList(s.getAttachments().split("\n"));
    }

    /** Sends the brief to the team as a numbered website request. */
    @Transactional
    public SubmitResult submit(String sessionId, UUID ownerIdOrNull) {
        IntakeSession s = sessions.findById(sessionId).orElseThrow(() -> ApiErrors.notFound("Conversation"));
        if (s.getWebsiteRequestId() != null) return new SubmitResult(s.getWebsiteRequestId(), "Already sent to our team.");
        WebsiteRequirements r;
        try {
            r = json.readValue(s.getRequirementsJson() == null ? "{}" : s.getRequirementsJson(), WebsiteRequirements.class);
        } catch (Exception e) {
            throw ApiErrors.badRequest("Please answer a few questions first.");
        }
        if (blank(r.businessName()) || blank(r.contactName()) || blank(r.email()))
            throw ApiErrors.badRequest("Please share your business name, your name and your email first.");
        String pkg = webdev.packages().stream().map(WebdevProperties.WebPackage::code)
            .filter(c -> c.equals(r.packageCode())).findFirst().orElse("CUSTOM");
        String notes = r.toBrief() + (s.getAttachments().isBlank() ? "" : "\nFiles shared:\n" + s.getAttachments());
        WebdevService.RequestView view = webdev.submit(ownerIdOrNull, new WebdevService.RequestForm(pkg,
            "IMPROVE_WEBSITE".equals(r.need()) && !blank(r.currentWebsite()) ? "IMPROVE_WEBSITE" : "NEW_WEBSITE",
            r.businessName(), r.contactName(), r.email(), r.phone(), r.currentWebsite(),
            r.pages() == null ? null : r.pages().size(), notes,
            cut(r.businessType(), 80), null, null, null, cut(r.timeline(), 40)));   // location stays in the brief
        s.submitted(view.id());
        return new SubmitResult(view.id(), "Thanks! Your website brief was sent to our team. We'll contact you within 1 business day.");
    }

    private static String cut(String s, int max) { return s == null || s.isBlank() ? null : s.length() > max ? s.substring(0, max) : s.strip(); }

    public void reset(String sessionId) {
        memory.clear("ba-" + sessionId);
    }

    private static boolean blank(String v) { return v == null || v.isBlank(); }

    private static String read(Resource r) {
        try {
            return r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
