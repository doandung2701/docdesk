package com.devcalost.llmapp.cost;

import static org.assertj.core.api.Assertions.assertThat;

import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.rag.Citation;
import com.devcalost.llmapp.support.FakeEmbeddingConfig;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Needs Postgres and Redis running. Uses Redis database 1, set in build.gradle. */
@SpringBootTest
@Import(FakeEmbeddingConfig.class)
class CacheTest {

  @Autowired ExactCache exact;
  @Autowired SemanticCache semantic;
  @Autowired StringRedisTemplate redis;
  @Autowired JdbcClient jdbc;

  private final AskResponse answer = new AskResponse("Go to Settings > Export [1].",
      List.of(new Citation(1, "export-highlights.md", "Export highlights")), "How do I export my highlights?",
      "llama3.2", 120, false);

  @BeforeEach
  void clean() {
    redis.getConnectionFactory().getConnection().serverCommands().flushDb();
    jdbc.sql("TRUNCATE semantic_cache").update();
  }

  @Test
  void exactCacheIgnoresCaseSpacesAndQuestionMarks() {
    exact.put("How do I export my highlights?", answer);
    assertThat(exact.get("how do i  export my highlights")).contains(answer);
    assertThat(exact.get("How do I delete my account?")).isEmpty();
  }

  @Test
  void semanticCacheFindsTheSameQuestionReworded() {
    semantic.put("How do I export my highlights?", answer);
    assertThat(semantic.get("export my highlights how do I")).isPresent();
    assertThat(semantic.get("What payment methods do you accept?")).isEmpty();
  }
}