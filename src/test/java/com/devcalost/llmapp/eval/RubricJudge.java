package com.devcalost.llmapp.eval;

import org.springframework.ai.chat.client.ChatClient;

/** An LLM judge with a written rubric. Scores are 1 to 5; 4 or more counts as a pass. */
public class RubricJudge {

  public record Verdict(int faithfulness, int helpfulness, String reason) {
    public boolean pass() {
      return faithfulness >= 4 && helpfulness >= 4;
    }
  }

  private static final String RUBRIC = """
            You grade answers from a support assistant. Use only the sources to judge facts.
            faithfulness: 5 = every claim is supported by the sources; 3 = one unsupported detail; 1 = mostly unsupported.
            helpfulness: 5 = answers the question directly with the steps needed; 3 = partly answers; 1 = does not answer.
            If the sources do not contain the answer and the answer says it does not know, give 5 for both.
            Give a one-sentence reason.""";

  private final ChatClient judge;

  public RubricJudge(ChatClient judge) {
    this.judge = judge;
  }

  public Verdict grade(String question, String sources, String answer) {
    return judge.prompt()
        .system(RUBRIC)
        .user("Question:\n" + question + "\n\nSources:\n" + sources + "\n\nAnswer:\n" + answer)
        .call()
        .entity(Verdict.class);
  }
}