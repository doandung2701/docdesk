package com.devcalost.llmapp.llm;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
public class LlmGatewayTest {

  @MockitoBean
  ChatModel chatModel;

  @Autowired
  LlmGateway gateway;

  @Autowired
  JdbcClient jdbc;

  @Test
  void logsEveryCall() {
    ChatResponse fake = new ChatResponse(List.of(new Generation(new AssistantMessage("Hello from a fake model"))));
    when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
    when(chatModel.call(any(Prompt.class))).thenReturn(fake);

    long before = jdbc.sql("SELECT count(*) FROM calls").query(Long.class).single();
    var result = gateway.complete("test-v0", "You are a test.", "Say hello", 0.0);
    long after = jdbc.sql("SELECT count(*) FROM calls").query(Long.class).single();

    assertThat(result.text()).isEqualTo("Hello from a fake model");
    assertThat(after).isEqualTo(before + 1);
  }
}
