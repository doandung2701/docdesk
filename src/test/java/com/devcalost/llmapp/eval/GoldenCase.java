package com.devcalost.llmapp.eval;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public record GoldenCase(String id, String category, String question, List<String> mustContain) {
  private static final JsonMapper mapper = JsonMapper.builder().build();
  public static List<GoldenCase> load(String file) {
    String text = null;
    try {
      text = new ClassPathResource(file).
          getContentAsString(StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return text.lines()
        .filter(line -> !line.isBlank())
        .map(line -> {
          try {
            return mapper.readValue(line, GoldenCase.class);
          } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
          }
        })
        .toList();
  }
}
