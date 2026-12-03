package com.hellobizusa.assistant.internal;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/** Structured output: Spring AI converts the model's JSON into this record. */
public record BusinessAnswer(
    @JsonPropertyDescription("Short, friendly answer for the visitor (2-4 sentences, plain text).") String reply,
    @JsonPropertyDescription("Businesses recommended, ONLY from the listings provided. Empty if none fit.") List<Recommendation> recommendations,
    @JsonPropertyDescription("Up to 3 short follow-up questions the visitor might ask next.") List<String> followUpQuestions) {

    public record Recommendation(
        @JsonPropertyDescription("The businessId exactly as given in the listing data.") String businessId,
        @JsonPropertyDescription("Business name.") String name,
        @JsonPropertyDescription("One short reason it fits the request.") String why) {}
}
