package com.devcalost.llmapp.ship;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "docdesk.security.api-keys=k-ana:u-100,k-ben:u-200")
@AutoConfigureMockMvc
@AutoConfigureMetrics
class ShipTest {

  @Autowired MockMvc mvc;
  @Autowired JdbcClient jdbc;

  @Test
  void apiNeedsAKeyAndTheKeyDecidesTheUser() throws Exception {
    jdbc.sql("DELETE FROM tickets").update();
    jdbc.sql("INSERT INTO tickets (user_id, category, summary) VALUES ('u-200', 'BILLING', 'ben only')").update();

    mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
    // Ana sends Ben's user id, but her key wins: she sees none of Ben's tickets.
    mvc.perform(get("/api/tickets").header("X-Api-Key", "k-ana").header("X-User-Id", "u-200"))
        .andExpect(status().isOk())
        .andExpect(content().json("[]"));
    mvc.perform(get("/api/tickets").header("X-Api-Key", "k-ben"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("ben only")));
  }

  @Test
  void savesFeedback() throws Exception {
    jdbc.sql("DELETE FROM feedback").update();
    mvc.perform(post("/api/feedback").header("X-Api-Key", "k-ana")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                                {"conversationId":"c1","question":"q","answer":"a","rating":-1,"comment":"wrong menu"}"""))
        .andExpect(status().isCreated());
    assertThat(jdbc.sql("SELECT count(*) FROM feedback").query(Long.class).single()).isEqualTo(1);
  }

  @Test
  void healthAndMetricsAreUp() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    mvc.perform(get("/actuator/prometheus")).andExpect(status().isOk());
  }

  @Test
  void servesTheChatPage() throws Exception {
    mvc.perform(get("/index.html")).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("DocDesk")));
  }
}