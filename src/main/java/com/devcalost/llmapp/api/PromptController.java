package com.devcalost.llmapp.api;


import com.devcalost.llmapp.llm.LlmGateway;
import com.devcalost.llmapp.llm.PromptRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
class PromptController {

  record PromptRequest(@NotBlank String question, String version) {}

  private final LlmGateway llm;
  private final PromptRegistry prompts;

  PromptController(LlmGateway llm, PromptRegistry prompts) {
    this.llm = llm;
    this.prompts = prompts;
  }

  @PostMapping("/prompt")
  LlmGateway.LlmResult answer(@Valid @RequestBody PromptRequest req) {
    String version = req.version() == null ? "v1" : req.version();
    String system = prompts.render("answer", version, Map.of("product", "Pagewren"));
    return llm.complete("answer:" + version, system, req.question(), 0.0);
  }
}