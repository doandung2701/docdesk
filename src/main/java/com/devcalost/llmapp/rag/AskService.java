package com.devcalost.llmapp.rag;
import com.devcalost.llmapp.llm.PromptRegistry;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.session.Session;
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
  private final int topK;

  public AskService(@Qualifier("conversationClient") ChatClient conversationClient, PromptRegistry prompts,
                    QueryRewriter rewriter, Retriever retriever,
                    @Value("${docdesk.retrieval.top-k:6}") int topK) {
    this.conversationClient = conversationClient;
    this.prompts = prompts;
    this.rewriter = rewriter;
    this.retriever = retriever;
    this.topK = topK;
  }
  public AskResponse ask(String conversationId, String question) {
    var standalone = rewriter.standalone(conversationId, question);
    var sources = sources(standalone);
    var system = prompts.render("answer", "v3", Map.of("product", "Pagewren", "sources", numbered(sources)));
    var anwser = conversationClient.prompt()
        .system(system)
        .user(question)
        .advisors(SessionAdvisors.session(conversationId))
        .call().content();
    return new AskResponse(anwser, cited(anwser, sources), standalone);
  }

  /** Ranked chunks, cut to the passage budget, strongest at the edges. */
  public List<Document> sources(String standaloneQuestion) {
    var ranked = retriever.retrieve(standaloneQuestion, topK);
    return ContextBuilder
        .edgeOrder(ContextBuilder.fit(ranked, ContextBuilder.Budget.standard().passages()));
  }

  public static String numbered(List<Document> sources) {
    var sb = new StringBuilder();
    for(int i = 0; i < sources.size(); i++) {
      var d = sources.get(i);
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
    var numbers = new LinkedHashSet<Integer>();
    Matcher matcher = CITE.matcher(answer == null ? "" : answer);
    while(matcher.find()) {
      var n = Integer.parseInt(matcher.group(1));
      if (n >= 1 && n <= sources.size()) {
        numbers.add(n);
      }
    }
    var out = new ArrayList<Citation>();
    for (int n : numbers) {
      var d = sources.get(n - 1);
      out.add(new Citation(
          n, (String) d.getMetadata().get("source"),
          (String) d.getMetadata().get("title")
      ));
    }
    return out;
  }


}
