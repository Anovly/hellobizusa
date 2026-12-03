package com.hellobizusa.assistant.internal;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/**
 * Prompt advisor: adds the visitor's place (state/city) and the house rules to the system
 * prompt on every call, so the model only recommends real, nearby listings.
 * Runs first (highest precedence) so later advisors (memory, RAG) see the final prompt.
 */
@Component
class HelloBizPromptAdvisor implements BaseAdvisor {
    static final String STATE = "hellobiz_state";
    static final String CITY = "hellobiz_city";
    static final String STATE_NAME = "hellobiz_state_name";

    @Override
    public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
        Object state = request.context().getOrDefault(STATE, "AZ");
        Object stateName = request.context().getOrDefault(STATE_NAME, state);
        Object city = request.context().get(CITY);
        String place = city != null && !city.toString().isBlank() ? city + ", " + state : stateName.toString();
        String rules = """

            Visitor context: they are browsing HelloBizUSA for %s.
            House rules:
            - Recommend only businesses that appear in the provided listing data or tool results. Never invent names, phone numbers, addresses, hours or prices.
            - Prefer businesses in %s. Online coaching & courses listings serve every state.
            - If nothing fits, say so kindly and suggest a nearby category or browsing the directory.
            - Ownership labels (women-owned, Black-owned, Latina-owned...) come from the listing data only; never guess anyone's identity.
            - Mention a coupon only if the listing data includes one.
            - Do not give medical, legal or financial advice. Keep answers short and warm.
            """.formatted(place, place);
        Prompt p = request.prompt();
        List<Message> messages = new ArrayList<>(p.getInstructions());
        boolean found = false;
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i) instanceof SystemMessage sm) {
                messages.set(i, new SystemMessage(sm.getText() + rules));
                found = true;
                break;
            }
        }
        if (!found) messages.add(0, new SystemMessage(rules));
        return request.mutate().prompt(new Prompt(messages, p.getOptions())).build();
    }

    @Override
    public ChatClientResponse after(ChatClientResponse response, AdvisorChain chain) {
        return response;
    }

    @Override
    public int getOrder() { return Ordered.HIGHEST_PRECEDENCE + 100; }

    @Override
    public String getName() { return "HelloBizPromptAdvisor"; }
}
