package com.devcalost.llmapp.rag;

import com.devcalost.llmapp.guard.GuardAdvisors;
import com.devcalost.llmapp.guard.InjectionDetector;
import com.devcalost.llmapp.guard.PiiRedactor;
import com.devcalost.llmapp.llm.PromptRegistry;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * The same answer as AskService, sent token by token. The guard advisors only wrap call(),
 * so the input checks run here before streaming starts.
 */
@Service
public class StreamingAnswers {

  private final ChatClient conversationClient;
  private final PromptRegistry prompts;
  private final QueryRewriter rewriter;
  private final AskService ask;
  private final PiiRedactor pii;

  public StreamingAnswers(@Qualifier("conversationClient") ChatClient conversationClient, PromptRegistry prompts,
                          QueryRewriter rewriter, AskService ask, PiiRedactor pii) {
    this.conversationClient = conversationClient;
    this.prompts = prompts;
    this.rewriter = rewriter;
    this.ask = ask;
    this.pii = pii;
  }


  public Flux<String> stream(String conversationId, String question) {
    if (InjectionDetector.looksLikeInjection(question)) {
      return Flux.just(GuardAdvisors.REFUSAL);
    }
    var clean = pii.redact(question);
    var standalone = rewriter.standalone(conversationId, clean);
    var sources = ask.sources(standalone);
    var system = prompts.render("answer", "v3",
        Map.of("product", "Pagewren", "sources", AskService.numbered(sources)));
    return conversationClient.prompt()
        .system(system)
        .user(clean)
        .advisors(SessionAdvisors.session(conversationId))
        .stream().content();
  }


}
