package com.devcalost.llmapp.cost;

import com.devcalost.llmapp.rag.AskResponse;
import java.util.Optional;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Similar question, same answer: the nearest cached question in pgvector, if it is close enough. */
@Component
public class SemanticCache {

  private final EmbeddingModel embeddings;
  private final JdbcClient jdbc;
  private final double maxDistance;
  private final JsonMapper json = JsonMapper.builder().build();

  public SemanticCache(EmbeddingModel embeddings, JdbcClient jdbc,
                       @Value("${docdesk.cache.semantic-distance:0.08}") double maxDistance) {
    this.embeddings = embeddings;
    this.jdbc = jdbc;
    this.maxDistance = maxDistance;
  }

  public Optional<AskResponse> get(String question) {
    return get(question, maxDistance);
  }

  /** Step 12 uses a looser distance when the model is down: a near answer beats no answer. */
  public Optional<AskResponse> get(String question, double maxDistance) {
    String vector = toLiteral(embeddings.embed(question));
    return jdbc.sql("""
                        SELECT answer_json, embedding <=> CAST(:v AS vector) AS distance
                        FROM semantic_cache
                        WHERE created_at > now() - interval '1 day'
                        ORDER BY embedding <=> CAST(:v AS vector)
                        LIMIT 1""")
        .param("v", vector)
        .query((rs, i) -> rs.getDouble("distance") <= maxDistance ? rs.getString("answer_json") : null)
        .optional()
        .map(j -> json.readValue(j, AskResponse.class));
  }

  public void put(String question, AskResponse response) {
    jdbc.sql("INSERT INTO semantic_cache (question, answer_json, embedding) VALUES (:q, :a, CAST(:v AS vector))")
        .param("q", question)
        .param("a", json.writeValueAsString(response))
        .param("v", toLiteral(embeddings.embed(question)))
        .update();
  }

  static String toLiteral(float[] v) {
    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < v.length; i++) {
      if (i > 0) sb.append(',');
      sb.append(v[i]);
    }
    return sb.append(']').toString();
  }
}