package com.devcalost.llmapp.cost;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "docdesk.limits.requests-per-minute=3")
@AutoConfigureMockMvc
class RateLimitFilterTest {

  @Autowired MockMvc mvc;

  @Test
  void theFourthCallInAMinuteIsRejected() throws Exception {
    String user = "u-" + UUID.randomUUID();
    for (int i = 0; i < 3; i++) {
      mvc.perform(get("/api/tickets").header("X-User-Id", user)).andExpect(status().isOk());
    }
    mvc.perform(get("/api/tickets").header("X-User-Id", user)).andExpect(status().isTooManyRequests());
  }
}