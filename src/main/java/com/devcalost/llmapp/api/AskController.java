package com.devcalost.llmapp.api;

import com.devcalost.llmapp.llm.LlmGateway;
import com.devcalost.llmapp.llm.PromptRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AskController {
  record AskRequest(@NotBlank String question, Double temperature) {}

  private final LlmGateway llm;
  public AskController(LlmGateway llm) {
    this.llm = llm;
  }
  @PostMapping("/ask")
  LlmGateway.LlmResult ask(@Valid @RequestBody AskRequest askRequest) {
    double t = askRequest.temperature() == null ? 0.0 : askRequest.temperature();
    return llm.complete("raw-v0", "You are a helpful assistant. Answer in at most 5 sentences.",
        askRequest.question(), t);
  }
}
