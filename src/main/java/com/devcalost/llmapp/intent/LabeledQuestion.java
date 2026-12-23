package com.devcalost.llmapp.intent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** One labeled question, read from a .jsonl file on the classpath. */
public record LabeledQuestion(String question, Intent intent) {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static List<LabeledQuestion> load(String classpathFile) {
    try {
      String text = new ClassPathResource(classpathFile).getContentAsString(StandardCharsets.UTF_8);
      return text.lines()
          .filter(line -> !line.isBlank())
          .map(LabeledQuestion::apply)
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static LabeledQuestion apply(String line) {
    try {
      return JSON.readValue(line, LabeledQuestion.class);
    } catch (JsonProcessingException e) {
      throw new UncheckedIOException(e);
    }
  }
}