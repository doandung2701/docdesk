package com.devcalost.llmapp.ship;

import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.rag.AskService;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

/**
 * Retries a model call that failed for a passing reason (timeout, 429, 503): 3 tries, 0.5 s then 1 s apart.
 * It is its own bean because @Retryable works through a proxy, so the call must come from another bean.
 */
@Component
public class ResilientAnswerer {

  private final AskService askService;

  public ResilientAnswerer(AskService askService) {
    this.askService = askService;
  }

  @Retryable(includes = TransientAiException.class,
  maxRetries =  2, delay =  500, multiplier = 2, jitter = 100)
  @ConcurrencyLimit(10)
  public AskResponse answer(String conversationId, String question, String standalone, String model) {
    return askService.answer(conversationId, question, standalone, model);
  }
}
