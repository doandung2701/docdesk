package com.devcalost.llmapp.cost;

import com.devcalost.llmapp.rag.AskResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Same question, same answer: a Redis lookup on a hash of the normalized question. */
@Component
public class ExactCache {

  private final StringRedisTemplate redis;
  private final Duration ttl;
  private final JsonMapper json = JsonMapper.builder().build();

  public ExactCache(StringRedisTemplate redis, @Value("${docdesk.cache.ttl:24h}") Duration ttl) {
    this.redis = redis;
    this.ttl = ttl;
  }

  public Optional<AskResponse> get(String question) {
    String value = redis.opsForValue().get(key(question));
    return Optional.ofNullable(value).map(v -> json.readValue(v, AskResponse.class));
  }

  public void put(String question, AskResponse response) {
    redis.opsForValue().set(key(question), json.writeValueAsString(response), ttl);
  }

  static String normalize(String question) {
    return question.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").replaceAll("[?.!\\s]+$", "").trim();
  }

  static String key(String question) {
    try {
      byte[] hash = MessageDigest.getInstance("SHA-256")
          .digest(normalize(question).getBytes(StandardCharsets.UTF_8));
      return "ask:" + HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}