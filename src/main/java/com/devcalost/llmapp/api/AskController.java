package com.devcalost.llmapp.api;

import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.rag.AskService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class AskController {

  record AskRequest(@NotBlank String conversationId, @NotBlank @Size(max = 2000) String question) {}

  private final AskService ask;

  AskController(AskService ask) {
    this.ask = ask;
  }

  @PostMapping("/ask")
  AskResponse ask(@Valid @RequestBody AskRequest req) {
    return ask.ask(req.conversationId(), req.question());
  }
}