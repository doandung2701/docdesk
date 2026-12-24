package com.devcalost.llmapp.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.devcalost.llmapp.support.FakeChatModels;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.session.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Checks the wiring of /api/chat and session memory without a real model. */
@SpringBootTest
class ChatFlowTest {

  @MockitoBean ChatModel chatModel;
  @Autowired ChatController controller;
  @Autowired SessionService sessions;

  @Test
  void remembersTheConversation() {
    FakeChatModels.alwaysAnswer(chatModel, "Go to Settings > Export.");
    String id = "test-" + UUID.randomUUID();

    controller.chat(new ChatController.ChatRequest(id, "How do I export highlights?"));
    controller.chat(new ChatController.ChatRequest(id, "And on Android?"));

    assertThat(sessions.getMessages(id)).hasSize(4);
  }
}