package com.patchsmith.service;

import com.patchsmith.dto.Issue;
import com.patchsmith.dto.Spec;
import com.patchsmith.dto.SpecResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class SpecService {

    /** Keeps one call well inside the free tier's tokens-per-minute limit. */
    private static final int MAX_BODY_CHARS = 8_000;

    private static final int MAX_ATTEMPTS = 2;
    private static final Logger log = LoggerFactory.getLogger(SpecService.class);

    private final ChatClient chatClient;
    private final Resource systemPrompt;

    public SpecService(ChatClient.Builder chatClientBuilder,
                       @Value("classpath:prompts/spec-system.st") Resource systemPrompt) {
        this.chatClient = chatClientBuilder.build();
        this.systemPrompt = systemPrompt;
    }

    public SpecResult generate(Issue issue) {
        String body = issue.body().length() > MAX_BODY_CHARS
                ? issue.body().substring(0, MAX_BODY_CHARS)
                : issue.body();

        String userText = "Issue title: " + issue.title() + "\n\nIssue body:\n" + body;
        RuntimeException lastError = null;

        // models sometimes return nothing or broken JSON, so try once more
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                var response = chatClient.prompt()
                        // low randomness: we want the facts from the issue, not creativity
                        .options(OpenAiChatOptions.builder().temperature(0.0))
                        .system(systemPrompt)
                        .user(userText)
                        .call()
                        .responseEntity(Spec.class); // adds the JSON format and converts the reply

                Spec spec = response.entity();
                if (!isComplete(spec)) {
                    throw new IllegalStateException("incomplete specification");
                }
                var usage = response.response().getMetadata().getUsage();
                return new SpecResult(spec, usage.getPromptTokens(), usage.getCompletionTokens());
            } catch (RuntimeException e) {
                log.warn("Attempt {} to generate the spec failed: {}", attempt, e.getMessage());
                lastError = e;
            }
        }
        throw new IllegalStateException(
                "The model did not return a usable specification: " + lastError.getMessage(), lastError);
    }

    private boolean isComplete(Spec spec) {
        return spec != null && spec.summary() != null && !spec.summary().isBlank()
                && spec.acceptanceCriteria() != null && spec.openQuestions() != null;
    }
}
