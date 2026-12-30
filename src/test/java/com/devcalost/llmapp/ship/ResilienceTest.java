package com.devcalost.llmapp.ship;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devcalost.llmapp.cost.AskPipeline;
import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.support.FakeEmbeddingConfig;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@Import(FakeEmbeddingConfig.class)
class ResilienceTest {

  @MockitoBean ChatModel chatModel;
  @Autowired AskPipeline pipeline;
  @Autowired StringRedisTemplate redis;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void clean() {
    redis.getConnectionFactory().getConnection().serverCommands().flushDb();
    jdbc.sql("TRUNCATE semantic_cache").update();
  }

  @Test
  void retriesThenFallsBackToTheCheapModelThenSaysBusy() {
    when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
    when(chatModel.call(any(Prompt.class))).thenThrow(new TransientAiException("503 overloaded"));

    // "Why" routes to the strong model first.
    AskResponse r = pipeline.ask("r-" + UUID.randomUUID(), "Why was I charged twice?");

    assertThat(r.answer()).isEqualTo(AskPipeline.BUSY);
    verify(chatModel, times(6)).call(any(Prompt.class)); // 3 tries strong + 3 tries cheap
  }
}