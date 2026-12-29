package com.devcalost.llmapp.rag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class LlmReranker {
  record Order(List<Integer> passages) {}

  private final ChatClient chat;
  private final String cheapModel;

  public LlmReranker(ChatClient chat, @Value("${docdesk.models.cheap}") String cheapModel) {
    this.chat = chat;
    this.cheapModel = cheapModel;
  }

  public List<Document> rerank(String question, List<Document> candidates, int k) {
    if (candidates.size() <= 1) {
      return candidates;
    }
    var sb = new StringBuilder();
    for (int i = 0; i < candidates.size(); i++) {
      var text = candidates.get(i).getText();
      if (StringUtils.hasText(text)) {
        sb.append('[').append(i + 1).append("] ").append(text, 0, Math.min(600, text.length())).append("\n\n");
      }
    }
    Order order;
    try {
      order = chat.prompt()
          .options(ChatOptions.builder().model(cheapModel).temperature(0.0))
          .system("Order the passages by how well they answer the question. "
              + "Return the passage numbers, best first. Leave out passages that do not help.")
          .user("Question: " + question + "\n\nPassages:\n" + sb)
          .call()
          .entity(Order.class);
    } catch (RuntimeException e) {
      return candidates.subList(0, Math.min(k, candidates.size()));
    }
    Set<Integer> seen = new LinkedHashSet<>();
    if (order != null && order.passages() != null) {
      for (Integer n : order.passages()) {
        if (n != null && n >= 1 && n <= candidates.size()) seen.add(n);
      }
    }
    List<Document> out = new ArrayList<>();
    for (int n : seen) out.add(candidates.get(n - 1));
    for (Document d : candidates) if (out.size() < k && !out.contains(d)) out.add(d);
    return out.subList(0, Math.min(k, out.size()));
  }
}
