package com.devcalost.llmapp.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TicketControllerTest {

  @Autowired MockMvc mvc;
  @Autowired JdbcClient jdbc;

  @Test
  void onlyTheOwnerCanConfirm() throws Exception {
    jdbc.sql("DELETE FROM tickets").update();
    long id = jdbc.sql("INSERT INTO tickets (user_id, category, summary) VALUES ('u-100', 'BUG_REPORT', 'x') RETURNING id")
        .query(Long.class).single();

    mvc.perform(post("/api/tickets/" + id + "/confirm").header("X-User-Id", "u-200"))
        .andExpect(status().isNotFound());
    mvc.perform(post("/api/tickets/" + id + "/confirm").header("X-User-Id", "u-100"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("OPEN"));
  }
}