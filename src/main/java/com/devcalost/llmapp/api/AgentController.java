package com.devcalost.llmapp.api;

import com.devcalost.llmapp.agent.SupportTools;
import com.devcalost.llmapp.guard.GuardAdvisors;
import com.devcalost.llmapp.llm.PromptRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The agent: the model decides which tools to call. X-User-Id stands in for real sign-in until step 12. */
@RestController
@RequestMapping("/api")
public class AgentController {

  record AgentRequest(@NotBlank @Size(max = 2000) String question) {}
  record AgentResponse(String answer) {}

  private final ChatClient chat;
  private final SupportTools tools;
  private final PromptRegistry prompts;
  private final GuardAdvisors guards;

  AgentController(ChatClient chat, SupportTools tools, PromptRegistry prompts, GuardAdvisors guards) {
    this.chat = chat;
    this.tools = tools;
    this.prompts = prompts;
    this.guards = guards;
  }

  @PostMapping("/agent")
  AgentResponse agent(@RequestHeader("X-User-Id") String userId, @Valid @RequestBody AgentRequest req) {
    String answer = chat.prompt()
        .system(prompts.render("agent", "v1", Map.of("product", "Pagewren")))
        .user(req.question())
        .advisors(guards.input(), guards.output())
        .tools(tools)
        .toolContext(Map.of("userId", userId))
        .call()
        .content();
    return new AgentResponse(answer);
  }
}