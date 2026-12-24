package com.devcalost.llmapp.rag;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.preretrieval.query.transformation.CompressionQueryTransformer;
import org.springframework.ai.rag.preretrieval.query.transformation.QueryTransformer;
import org.springframework.ai.session.SessionService;
import org.springframework.stereotype.Service;

/** Turns a follow-up such as "and on Android?" into a question that can be searched on its own. */
@Service
public class QueryRewriter {

  private final QueryTransformer transformer;
  private final SessionService sessions;

  public QueryRewriter(ChatClient.Builder chatClientBuilder, SessionService sessions) {
    this.transformer = CompressionQueryTransformer.builder().chatClientBuilder(chatClientBuilder).build();
    this.sessions = sessions;
  }

  public String standalone(String conversationId, String question) {
    List<Message> history = recentMessages(conversationId, 6);
    if (history.isEmpty()) {
      return question;
    }
    return transformer.transform(Query.builder().text(question).history(history).build()).text();
  }

  private List<Message> recentMessages(String conversationId, int max) {
    if (sessions.findById(conversationId) == null) {
      return List.of();
    }
    List<Message> all = sessions.getActiveMessages(conversationId);
    return all.subList(Math.max(0, all.size() - max), all.size());
  }
}