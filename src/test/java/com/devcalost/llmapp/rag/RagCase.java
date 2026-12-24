package com.devcalost.llmapp.rag;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

/** One line of rag-golden.jsonl: a question, the page that answers it and words the answer must contain. */
public record RagCase(String id, String question, String expectedSource, List<String> mustContain) {

  public static List<RagCase> load() {
    JsonMapper json = JsonMapper.builder().build();
    try (var in = new ClassPathResource("rag-golden.jsonl").getInputStream()) {
      return new String(in.readAllBytes()).lines().filter(l -> !l.isBlank())
          .map(l -> json.readValue(l, RagCase.class)).toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}