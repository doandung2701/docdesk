package com.devcalost.llmapp.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

/** Makes a @MockitoBean ChatModel answer every call with the same text. */
public final class FakeChatModels {

  private FakeChatModels() {}

  public static void alwaysAnswer(ChatModel chatModel, String text) {
    when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
    when(chatModel.call(any(Prompt.class)))
        .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(text)))));
  }
}