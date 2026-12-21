package com.devcalost.llmapp.configuration;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class ChatClientConfig {
  @Bean
  @Primary
  public ChatClient chatClient(ChatClient.Builder builder) {
    return builder.build();
  }
}
