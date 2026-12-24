package com.devcalost.llmapp.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import com.devcalost.llmapp.support.FakeEmbeddingConfig;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Runs without Ollama: a fake embedding model stands in. Postgres must be running. */
@SpringBootTest
@Import(FakeEmbeddingConfig.class)
class IngestorTest {

  @Autowired Ingestor ingestor;
  @Autowired VectorStore store;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void clean() {
    jdbc.sql("TRUNCATE vector_store").update();
  }

  @Test
  void secondRunAddsNothingAndSearchFindsThePage() throws Exception {
    Path corpus = Path.of("corpus");
    int first = ingestor.ingest(corpus);
    int second = ingestor.ingest(corpus);
    assertThat(first).isGreaterThan(50);
    assertThat(second).isZero();

    List<Document> hits = store.similaritySearch(
        SearchRequest.builder().query("reset password forgot link").topK(3).build());
    assertThat(hits).extracting(d -> d.getMetadata().get("source")).contains("reset-password.md");
  }
}