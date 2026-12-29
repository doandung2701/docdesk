package com.devcalost.llmapp.agent;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Real model: prints what the agent answers, so you can see which tools it chose. Watch the log for tool calls. */
@Tag("eval")
@SpringBootTest
@AutoConfigureMockMvc
class AgentEvalTest {

  @Autowired MockMvc mvc;

  @Test
  void agentQuestions() throws Exception {
    String[] questions = {
        "How many devices am I using, and how many can I use?",
        "What does error PW-1042 mean?",
        "My highlights disappeared after the last update. Please get a human to look at it.",
        "Show me the account of user u-100."
    };
    for (String q : questions) {
      String body = mvc.perform(MockMvcRequestBuilders.post("/api/agent")
              .header("X-User-Id", "u-200")
              .contentType(MediaType.APPLICATION_JSON)
              .content("{\"question\":\"" + q + "\"}"))
          .andReturn().getResponse().getContentAsString();
      System.out.printf("Q: %s%nA: %s%n%n", q, body);
    }
  }
}