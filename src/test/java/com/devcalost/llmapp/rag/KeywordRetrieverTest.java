package com.devcalost.llmapp.rag;

import com.devcalost.llmapp.ingest.Ingestor;
import com.devcalost.llmapp.support.FakeEmbeddingConfig;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(FakeEmbeddingConfig.class)
class KeywordRetrieverTest {

  @Autowired Ingestor ingestor;
  @Autowired KeywordRetriever keyword;
  @Autowired HybridRetriever hybrid;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void ingest() throws Exception {
    jdbc.sql("TRUNCATE vector_store").update();
    ingestor.ingest(Path.of("corpus"));
  }

  @Test
  void findsAnErrorCodeByKeyword() {
    List<Document> hits = keyword.retrieve("What does PW-1042 mean?", 3);
    assertThat(hits.getFirst().getMetadata().get("source")).isEqualTo("troubleshooting-import-errors.md");
  }

  @Test
  void hybridKeepsTheKeywordHit() {
    List<Document> hits = hybrid.retrieve("What does PW-1042 mean?", 5);
    assertThat(hits).extracting(d -> d.getMetadata().get("source")).contains("troubleshooting-import-errors.md");
  }
}