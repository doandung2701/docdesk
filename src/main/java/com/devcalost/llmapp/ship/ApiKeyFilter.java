package com.devcalost.llmapp.ship;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.*;


/**
 * Every /api call needs an X-Api-Key. The key decides the user: X-User-Id from the client is replaced,
 * so nobody can act as another user. With docdesk.security.api-keys empty, all calls pass (development).
 */
@Component
@Order(1)
public class ApiKeyFilter extends OncePerRequestFilter {

  private final Map<String, String> userByKey = new HashMap<>();

  public ApiKeyFilter(@Value("${docdesk.security.api-keys:}") String keys) {
    for (String pair : keys.split(",")) {
      String[] parts = pair.trim().split(":");
      if (parts.length == 2) userByKey.put(parts[0].trim(), parts[1].trim());
    }
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
    var userId = userByKey.get(request.getHeader("X-Api-Key"));
    if (userId == null) {
      response.setStatus(401);
      response.setContentType("application/json");
      response.getWriter().write("{\"error\":\"Missing or unknown X-Api-Key\"}");
      return;
    }
    filterChain.doFilter(new UserRequest(request, userId), response);
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
    return userByKey.isEmpty() || !request.getRequestURI().startsWith("/api/");
  }

  /** The request with X-User-Id set from the key. */
  private static final class UserRequest extends HttpServletRequestWrapper {
    private final String userId;

    UserRequest(HttpServletRequest request, String userId) {
      super(request);
      this.userId = userId;
    }

    @Override
    public String getHeader(String name) {
      return "X-User-Id".equalsIgnoreCase(name) ? userId : super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
      return "X-User-Id".equalsIgnoreCase(name) ? Collections.enumeration(List.of(userId)) : super.getHeaders(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
      List<String> names = new ArrayList<>(Collections.list(super.getHeaderNames()));
      if (names.stream().noneMatch("X-User-Id"::equalsIgnoreCase)) names.add("X-User-Id");
      return Collections.enumeration(names);
    }
  }

}
