package com.devcalost.llmapp.cost;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Counts tokens per UTC day in Redis. Over the limit, every answer uses the cheap model. */
@Component
public class DailyBudget {

  private final StringRedisTemplate redis;
  private final long dailyTokens;

  public DailyBudget(StringRedisTemplate redis, @Value("${docdesk.budget.daily-tokens:200000}") long dailyTokens) {
    this.redis = redis;
    this.dailyTokens = dailyTokens;
  }

  public boolean overLimit() {
    String used = redis.opsForValue().get(key());
    return used != null && Long.parseLong(used) >= dailyTokens;
  }

  public void add(int tokens) {
    if (tokens <= 0) return;
    redis.opsForValue().increment(key(), tokens);
    redis.expire(key(), Duration.ofDays(2));
  }

  private static String key() {
    return "budget:tokens:" + LocalDate.now(ZoneOffset.UTC);
  }
}