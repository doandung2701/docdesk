package com.devcalost.llmapp.llm;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** A ChatClient for grading answers: the strong model at temperature 0. Inject it with @Qualifier("judgeClient"). */
@Configuration
public class JudgeClientConfig {

  @Bean("judgeClient")
  ChatClient judgeClient(ChatModel chatModel, @Value("${docdesk.models.strong}") String strongModel) {
    return ChatClient.builder(chatModel)
        .defaultOptions(ChatOptions.builder().model(strongModel).temperature(0.0))
        .build();
  }
}