package com.devcalost.llmapp.llm;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class LlmGateway {
  public record LlmResult(String text, Integer inputTokens, Integer outputTokens,
                          long latencyMs, String model) {}
  private final ChatClient chat;
  private final JdbcClient jdbc;
  private static final int MAX_TOKEN = 800;
  private static final String PREPARE_SQL = """
      INSERT INTO calls(model, prompt_version, input_tokens, output_tokens, latency_ms) VALUES (?, ?, ?, ?, ?)
      """;
  public LlmGateway(ChatClient chat, JdbcClient jdbc) {
    this.chat = chat;
    this.jdbc = jdbc;
  }

  public LlmResult complete(String promptVersion, String system, String user, double temperature) {
    long start = System.nanoTime();
    ChatResponse response = chat.prompt()
        .system(system)
        .user(user)
        .options(ChatOptions
            .builder().temperature(temperature).maxTokens(MAX_TOKEN))
        .call()
        .chatResponse();
    long end = System.nanoTime();
    long ms = (end - start) / 1_000_000;
    Usage usage = response.getMetadata().getUsage();
    var model = response.getMetadata().getModel();
    jdbc.sql(PREPARE_SQL)
        .params(model, promptVersion, usage.getPromptTokens(), usage.getCompletionTokens(), ms)
        .update();
    return new LlmResult(
        response.getResult().getOutput().getText(),
        usage.getPromptTokens(),
        usage.getCompletionTokens(),
        ms,
        model
    );
  }
}
