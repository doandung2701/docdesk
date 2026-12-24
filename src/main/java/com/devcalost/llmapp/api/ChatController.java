package com.devcalost.llmapp.api;

import com.devcalost.llmapp.llm.PromptRegistry;
import com.devcalost.llmapp.rag.QueryRewriter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class ChatController {

  private static final Logger log = LoggerFactory.getLogger(ChatController.class);

  record ChatRequest(@NotBlank String conversationId, @NotBlank String question) {}
  record ChatResponseBody(String answer, String standaloneQuestion) {}

  private final ChatClient conversationClient;
  private final PromptRegistry prompts;
  private final QueryRewriter rewriter;

  ChatController(@Qualifier("conversationClient") ChatClient conversationClient,
                 PromptRegistry prompts, QueryRewriter rewriter) {
    this.conversationClient = conversationClient;
    this.prompts = prompts;
    this.rewriter = rewriter;
  }

  @PostMapping("/chat")
  ChatResponseBody chat(@Valid @RequestBody ChatRequest req) {
    String standalone = rewriter.standalone(req.conversationId(), req.question());
    String system = prompts.render("chat", "v1", Map.of("product", "Pagewren"));
    log.info("context system={} question={}", system.length() / 4, req.question().length() / 4);
    String answer = conversationClient.prompt()
        .system(system)
        .user(req.question())
        .advisors(SessionAdvisors.session(req.conversationId()))
        .call()
        .content();
    return new ChatResponseBody(answer, standalone);
  }
}