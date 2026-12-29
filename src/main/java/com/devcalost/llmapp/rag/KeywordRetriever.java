package com.devcalost.llmapp.rag;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/** Sparse retrieval with Postgres full-text search: good at exact words such as PW-1042 or SAML. */
@Component

public class KeywordRetriever implements Retriever {
  private static final Logger log = LoggerFactory.getLogger(KeywordRetriever.class);

  private final JdbcClient jdbc;
  private final JsonMapper json = JsonMapper.builder().build();

  public KeywordRetriever(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<Document> retrieve(String question, int k) {
    var query = orQuery(question);
    if (query.isEmpty()) {
      log.warn("No query found for question {}", question);
      return List.of();
    }
    return jdbc.sql("""
                    SELECT id::text as id, content, metadata::text as metadata,
                           ts_rank_cd(content_tsv, to_tsquery('english', :q)) as rank
                           FROM vector_store
                           WHERE content_tsv @@ to_tsquery('english', :q)
                           ORDER BY rank DESC
                           LIMIT :k
                    """)
        .param("q", query)
        .param("k", k)
        .query((rs, i) -> Document.builder()
            .id(rs.getString("id"))
            .text(rs.getString("content"))
            .metadata(readMetadata(rs.getString("metadata")))
            .score(rs.getDouble("rank"))
            .build())
        .list();
  }

  /** "What does PW-1042 mean?" becomes "what | does | pw | 1042 | mean": any word may match, rank decides. */
  static String orQuery(String question) {
    return Arrays.stream(question.toLowerCase(Locale.ROOT).split("[^a-z0-9]"))
        .filter(w -> w.length() >= 2)
        .distinct().collect(Collectors.joining(" | "));
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> readMetadata(String text) {
    try {
      return text == null ? Map.of() : json.readValue(text, Map.class);
    } catch (JsonProcessingException e) {
      log.error("Could not parse metadata json", e);
      return Map.of();
    }
  }
}
