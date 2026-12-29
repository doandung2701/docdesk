package com.devcalost.llmapp.llm;

import org.springframework.ai.chat.metadata.Usage;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Writes one row to the calls table per model call, like LlmGateway does. */
@Component
public class CallLog {

  private final JdbcClient jdbc;

  public CallLog(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public void record(String model, String promptVersion, Usage usage, long latencyMs) {
    var in = usage == null ? null : usage.getPromptTokens();
    var out = usage == null ? null : usage.getCompletionTokens();
    jdbc.sql("""
                INSERT INTO calls (model, prompt_version, input_tokens, output_tokens, latency_ms)
                VALUES (?, ?, ?, ?, ?)""")
        .params(model, promptVersion, in, out, latencyMs)
        .update();
  }
}
