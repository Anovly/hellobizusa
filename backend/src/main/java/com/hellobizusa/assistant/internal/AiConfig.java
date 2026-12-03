package com.hellobizusa.assistant.internal;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

/**
 * Spring AI wiring. Advisor order (first to last):
 *  1. HelloBizPromptAdvisor - adds place + house rules to the system prompt
 *  2. SafeGuardAdvisor      - refuses requests containing blocked terms
 *  3. MessageChatMemoryAdvisor - loads/saves the conversation (JDBC, last 20 messages)
 *  4. QuestionAnswerAdvisor - RAG: adds the most relevant listings from pgvector
 *  5. SimpleLoggerAdvisor   - debug logging (set logging level to DEBUG to see prompts)
 */
@Configuration
class AiConfig {

    @Bean
    ChatMemory chatMemory(ChatMemoryRepository repository) {
        // JdbcChatMemoryRepository is auto-configured from spring-ai-starter-model-chat-memory-repository-jdbc
        return MessageWindowChatMemory.builder().chatMemoryRepository(repository).maxMessages(20).build();
    }

    @Bean
    ChatClient chatClient(ChatClient.Builder builder, ChatMemory memory, VectorStore vectorStore,
                          HelloBizPromptAdvisor promptAdvisor,
                          @Value("classpath:/prompts/assistant-system.st") Resource systemPrompt,
                          @Value("classpath:/prompts/site-guide.md") Resource siteGuide) throws java.io.IOException {
        // House rules + the site guide (plans, prices, features), so AI Support can answer questions about HelloBizUSA too.
        String guide = siteGuide.getContentAsString(java.nio.charset.StandardCharsets.UTF_8).replaceFirst("(?s)^<!--.*?-->\\s*", "");
        return builder
            .defaultSystem(systemPrompt.getContentAsString(java.nio.charset.StandardCharsets.UTF_8) + "\n\n" + guide)
            .defaultAdvisors(
                promptAdvisor,
                new SafeGuardAdvisor(List.of("social security number", "credit card number", "bank account number", "password")),
                MessageChatMemoryAdvisor.builder(memory).build(),
                QuestionAnswerAdvisor.builder(vectorStore)
                    .searchRequest(SearchRequest.builder().topK(8).similarityThreshold(0.30).build())
                    .build(),
                new SimpleLoggerAdvisor())
            .build();
    }

    /** Separate client without memory/RAG for one-off jobs (AI listing builder). */
    @Bean
    ChatClient utilityChatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    /** Exposes the directory tools to MCP clients when spring.ai.mcp.server.enabled=true. */
    @Bean
    ToolCallbackProvider directoryToolProvider(DirectoryTools tools) {
        return MethodToolCallbackProvider.builder().toolObjects(tools).build();
    }
}
