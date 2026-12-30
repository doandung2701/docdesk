package com.devcalost.llmapp.llm;

import com.devcalost.llmapp.guard.GuardAdvisors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** A second ChatClient that remembers each conversation. Inject it with @Qualifier("conversationClient"). */
@Configuration
public class ConversationClientConfig {

  @Bean
  ChatClient conversationClient(ChatModel chatModel, SessionService sessionService, GuardAdvisors guards) {
    return ChatClient.builder(chatModel)
        .defaultAdvisors(guards.input(), guards.output())
        .defaultAdvisors(SessionAdvisors.builder(sessionService)
            .compaction(new TurnCountTrigger(20), WindowCompactionStrategy.builder().lastTurns(10).build())
            .build())
        .build();
  }
}