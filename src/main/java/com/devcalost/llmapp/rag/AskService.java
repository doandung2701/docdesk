package com.devcalost.llmapp.rag;

import com.devcalost.llmapp.llm.CallLog;
import com.devcalost.llmapp.llm.PromptRegistry;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.document.Document;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Retrieval-augmented answers: rewrite, retrieve, number the sources, answer, keep the citations used. */
@Service
public class AskService {

  private static final Pattern CITE = Pattern.compile("\\[(\\d+)]");

  private final ChatClient conversationClient;
  private final PromptRegistry prompts;
  private final QueryRewriter rewriter;
  private final Retriever retriever;
  private final CallLog callLog;
  private final int topK;

  public AskService(@Qualifier("conversationClient") ChatClient conversationClient, PromptRegistry prompts,
                    QueryRewriter rewriter, Retriever retriever, CallLog callLog,
                    @Value("${docdesk.retrieval.top-k:6}") int topK) {
    this.conversationClient = conversationClient;
    this.prompts = prompts;
    this.rewriter = rewriter;
    this.retriever = retriever;
    this.callLog = callLog;
    this.topK = topK;
  }

  public AskResponse ask(String conversationId, String question) {
    return answer(conversationId, question, rewriter.standalone(conversationId, question), null);
  }

  /** Answers with an already rewritten question. model may be null to use the configured default. */
  public AskResponse answer(String conversationId, String question, String standalone, String model) {
    List<Document> sources = sources(standalone);
    String system = prompts.render("answer", "v3",
        Map.of("product", "Pagewren", "sources", numbered(sources)));
    ChatClient.ChatClientRequestSpec spec = conversationClient.prompt()
        .system(system)
        .user(question)
        .advisors(SessionAdvisors.session(conversationId));
    if (model != null) {
      spec = spec.options(ChatOptions.builder().model(model));
    }
    long start = System.nanoTime();
    ChatResponse response = spec.call().chatResponse();
    long ms = (System.nanoTime() - start) / 1_000_000;
    String text = response.getResult().getOutput().getText();
    Usage usage = response.getMetadata().getUsage();
    String usedModel = response.getMetadata().getModel();
    callLog.record(usedModel, "answer:v3", usage, ms);
    int tokens = usage == null || usage.getTotalTokens() == null ? 0 : usage.getTotalTokens();
    return new AskResponse(text, cited(text, sources), standalone, usedModel, tokens, false);
  }

  /** Ranked chunks, cut to the passage budget, strongest at the edges. */
  public List<Document> sources(String standaloneQuestion) {
    List<Document> ranked = retriever.retrieve(standaloneQuestion, topK);
    return ContextBuilder.edgeOrder(ContextBuilder.fit(ranked, ContextBuilder.Budget.standard().passages()));
  }

  public static String numbered(List<Document> sources) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < sources.size(); i++) {
      Document d = sources.get(i);
      sb.append('[').append(i + 1).append("] ")
          .append(d.getMetadata().get("source")).append(" | ")
          .append(d.getMetadata().get("title")).append(" | updated ")
          .append(d.getMetadata().getOrDefault("updated", "unknown")).append('\n')
          .append(d.getText()).append("\n\n");
    }
    return sb.toString();
  }

  /** The sources whose numbers appear in the answer, in the order they first appear. */
  public static List<Citation> cited(String answer, List<Document> sources) {
    Set<Integer> numbers = new LinkedHashSet<>();
    Matcher m = CITE.matcher(answer == null ? "" : answer);
    while (m.find()) {
      int n = Integer.parseInt(m.group(1));
      if (n >= 1 && n <= sources.size()) numbers.add(n);
    }
    List<Citation> out = new ArrayList<>();
    for (int n : numbers) {
      Document d = sources.get(n - 1);
      out.add(new Citation(n, (String) d.getMetadata().get("source"), (String) d.getMetadata().get("title")));
    }
    return out;
  }
}