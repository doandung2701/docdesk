package com.devcalost.llmapp.triage;

import com.devcalost.llmapp.llm.PromptRegistry;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TriageService {
  private static final Logger LOGGER = LoggerFactory.getLogger(TriageService.class);
  private final ChatClient chat;
  private final PromptRegistry prompts;
  private final Validator validator;
  public TriageService(ChatClient chat, PromptRegistry prompts, Validator validator) {
    this.chat = chat;
    this.prompts = prompts;
    this.validator = validator;
  }
  public Triage triage(String question) {
    var feedback = "";
    for (var attempt = 0; attempt < 3; attempt++) {
      try {
        var t = callModel(question, feedback);
        var errors = validator.validate(t);
        if (errors.isEmpty()) {
          return t;
        }
        feedback = "Your last answer broke the rules: " + errors.stream()
            .map(e -> e.getPropertyPath() + " " + e.getMessage())
            .collect(Collectors.joining("; "));
      } catch (RuntimeException e){
        LOGGER.warn("triage attempt {} failed: {}", attempt + 1, e.getMessage());
        feedback = "Your last answer could not be read. Return only the JSON object.";
      }
    }
    return Triage.fallback(question);
  }
  private Triage callModel(String question, String feedback) {
    return chat.prompt()
        .system(
            prompts.render("triage", "v1",
                Map.of("product", "Pagewren","feedback", feedback))
        )
        .user(question)
        .call()
        .entity(Triage.class,
            entityParamSpec -> entityParamSpec
                .useProviderStructuredOutput().validateSchema());
  }
}
