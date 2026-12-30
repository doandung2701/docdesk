package com.devcalost.llmapp.cost;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** A fixed one-minute window per user (or per IP address) on every /api call. Runs after ApiKeyFilter (step 12). */
@Component
@Order(2)
public class RateLimitFilter extends OncePerRequestFilter {

  private final StringRedisTemplate redis;
  private final int perMinute;

  public RateLimitFilter(StringRedisTemplate redis, @Value("${docdesk.limits.requests-per-minute:20}") int perMinute) {
    this.redis = redis;
    this.perMinute = perMinute;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return !request.getRequestURI().startsWith("/api/");
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String who = request.getHeader("X-User-Id") != null ? request.getHeader("X-User-Id") : request.getRemoteAddr();
    long minute = System.currentTimeMillis() / 60_000;
    String key = "rate:" + who + ":" + minute;
    Long count = redis.opsForValue().increment(key);
    if (count != null && count == 1) {
      redis.expire(key, Duration.ofSeconds(70));
    }
    if (count != null && count > perMinute) {
      response.setStatus(429);
      response.setHeader("Retry-After", String.valueOf(60 - (System.currentTimeMillis() / 1000) % 60));
      response.setContentType("application/json");
      response.getWriter().write("{\"error\":\"Too many requests. Try again in a minute.\"}");
      return;
    }
    chain.doFilter(request, response);
  }
}