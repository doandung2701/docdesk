package com.devcalost.llmapp.rag;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

/** Ten turns in one conversation; turn 6 is a follow-up. Run with ./gradlew evalTest. */
@Tag("eval")
@SpringBootTest
class ConversationTest {

  @Autowired @Qualifier("conversationClient") ChatClient conversationClient;
  @Autowired QueryRewriter rewriter;

  @Test
  void followUpBecomesAStandaloneQuestion() {
    String id = "test-" + UUID.randomUUID();
    List<String> turns = List.of(
        "Hi, I use Pagewren on my iPhone.",
        "How do I export my highlights?",
        "Which formats can I choose?",
        "Thanks.",
        "Can I export only one book?",
        "And on Android?",
        "Is CSV included?",
        "Do tags come along?",
        "Great.",
        "Bye.");
    for (int i = 0; i < turns.size(); i++) {
      String standalone = rewriter.standalone(id, turns.get(i));
      if (i == 5) {
        System.out.println("REWRITTEN turn 6: " + standalone);
        assertThat(standalone.toLowerCase()).contains("export");
      }
      conversationClient.prompt().user(turns.get(i)).advisors(SessionAdvisors.session(id)).call().content();
    }
  }
}