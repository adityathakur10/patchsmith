package com.patchsmith.service;

import static org.junit.jupiter.api.Assertions.*;

import com.patchsmith.dto.Issue;
import com.patchsmith.dto.SpecResult;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.core.io.ClassPathResource;

/** Uses a fake model, so it needs no API key and costs nothing. */
class SpecServiceTest {

    private SpecService serviceThatAnswers(String reply) {
        ChatModel fakeModel = prompt ->
                new ChatResponse(List.of(new Generation(new AssistantMessage(reply))));
        return new SpecService(ChatClient.builder(fakeModel),
                new ClassPathResource("prompts/spec-system.st"));
    }

    @Test
    void turnsTheReplyIntoASpec() {
        var service = serviceThatAnswers("""
                {"summary":"Signup fails on an empty name",
                 "acceptanceCriteria":["An empty name returns 400"],
                 "openQuestions":[]}
                """);

        // braces in the issue must not be read as template placeholders
        SpecResult result = service.generate(new Issue("Signup {broken}", "name = {}"));

        assertEquals("Signup fails on an empty name", result.spec().summary());
        assertEquals(1, result.spec().acceptanceCriteria().size());
    }

    @Test
    void rejectsAnIncompleteReply() {
        var service = serviceThatAnswers("{\"summary\":\"only a summary\"}");

        assertThrows(IllegalStateException.class, () -> service.generate(new Issue("t", "b")));
    }

    @Test
    void failsClearlyOnAnEmptyReply() {
        var service = serviceThatAnswers("");

        var error = assertThrows(IllegalStateException.class,
                () -> service.generate(new Issue("t", "b")));

        assertTrue(error.getMessage().contains("usable specification"), error.getMessage());
    }
}
