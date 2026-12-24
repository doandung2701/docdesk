package com.devcalost.llmapp.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.devcalost.llmapp.ingest.Ingestor;
import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.support.FakeChatModels;
import com.devcalost.llmapp.support.FakeEmbeddingConfig;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Checks the wiring of /api/ask: retrieval, numbered sources and citations, with fake models. */
@SpringBootTest
@Import(FakeEmbeddingConfig.class)
class AskFlowTest {

  @MockitoBean ChatModel chatModel;
  @Autowired AskController controller;
  @Autowired Ingestor ingestor;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void ingest() throws Exception {
    jdbc.sql("TRUNCATE vector_store").update();
    ingestor.ingest(Path.of("corpus"));
  }

  @Test
  void answersWithCitations() {
    FakeChatModels.alwaysAnswer(chatModel, "Use Forgot password on the sign-in page [1].");
    AskResponse r = controller.ask(new AskController.AskRequest("t-" + UUID.randomUUID(), "How do I reset my password?"));
    assertThat(r.citations()).hasSize(1);
    assertThat(r.citations().getFirst().source()).isNotBlank();
  }
}