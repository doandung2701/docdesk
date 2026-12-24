package com.devcalost.llmapp.rag;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

/** One line of src/test/resources/retrieval.jsonl: a query and the file that should come back. */
public record RetrievalCase(String query, String expected) {

  public static List<RetrievalCase> load() {
    JsonMapper json = JsonMapper.builder().build();
    try {
      return new ClassPathResource("retrieval.jsonl").getContentAsString(StandardCharsets.UTF_8)
          .lines().filter(l -> !l.isBlank()).map(l -> json.readValue(l, RetrievalCase.class)).toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}