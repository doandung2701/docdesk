package com.devcalost.llmapp.cost;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.devcalost.llmapp.ingest.Ingestor;
import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.support.FakeChatModels;
import com.devcalost.llmapp.support.FakeEmbeddingConfig;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@Import(FakeEmbeddingConfig.class)
class AskPipelineTest {

  @MockitoBean ChatModel chatModel;
  @Autowired AskPipeline pipeline;
  @Autowired Ingestor ingestor;
  @Autowired StringRedisTemplate redis;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void setUp() throws Exception {
    redis.getConnectionFactory().getConnection().serverCommands().flushDb();
    jdbc.sql("TRUNCATE semantic_cache").update();
    jdbc.sql("TRUNCATE vector_store").update();
    ingestor.ingest(Path.of("corpus"));
  }

  @Test
  void theSecondSameQuestionIsServedFromCache() {
    FakeChatModels.alwaysAnswer(chatModel, "Use Forgot password on the sign-in page [1].");

    AskResponse first = pipeline.ask("c-" + UUID.randomUUID(), "How do I reset my password?");
    AskResponse second = pipeline.ask("c-" + UUID.randomUUID(), "How do I reset my password?");

    assertThat(first.cached()).isFalse();
    assertThat(second.cached()).isTrue();
    verify(chatModel, times(1)).call(any(Prompt.class));
  }
}