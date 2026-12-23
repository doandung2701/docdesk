package com.devcalost.llmapp.intent;

import com.devcalost.llmapp.llm.PromptRegistry;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class IntentClassifier {
  private static final Pattern ANSWER = Pattern.compile("ANSWER:\\s*([A-Z_]+)");

  private final ChatClient chat;
  private final PromptRegistry prompts;
  private final EmbeddingModel embeddingModel;
  private final List<LabeledQuestion> examples = LabeledQuestion.load("intents/examples.jsonl");
  private SimpleVectorStore exampleStore;

  public IntentClassifier(ChatClient chat, PromptRegistry prompts, EmbeddingModel embeddingModel) {
    this.chat = chat;
    this.prompts = prompts;
    this.embeddingModel = embeddingModel;
  }

  public Intent classify(String question, ClassifierMode mode, double temperature) {
    String reasoning = mode == ClassifierMode.FEW_SHOT_COT
        ? "First explain your reasoning in one or two sentences."
        : "Do not explain. Reply with the answer line only.";
    String system = prompts.render("classify", "v1", Map.of("reasoning", reasoning));

    List<Message> shots = new ArrayList<>();
    for (LabeledQuestion ex : pickExamples(question, mode)) {
      shots.add(new UserMessage(ex.question()));
      shots.add(new AssistantMessage("ANSWER: " + ex.intent()));
    }

    String text = chat.prompt()
        .system(system)
        .messages(shots)
        .user(question)
        .options(ChatOptions.builder().temperature(temperature))
        .call()
        .content();
    return parse(text);
  }

  static Intent parse(String text) {
    Matcher m = ANSWER.matcher(text == null ? "" : text);
    Intent found = Intent.OUT_OF_SCOPE;
    while (m.find()) {
      try {
        found = Intent.valueOf(m.group(1));
      } catch (IllegalArgumentException e) {
        found = Intent.OUT_OF_SCOPE;
      }
    }
    return found;
  }

  private List<LabeledQuestion> pickExamples(String question, ClassifierMode mode) {
    return switch (mode) {
      case ZERO_SHOT -> List.of();
      case FEW_SHOT_RANDOM -> {
        List<LabeledQuestion> copy = new ArrayList<>(examples);
        Collections.shuffle(copy, new Random(42));
        yield copy.subList(0, 5);
      }
      case FEW_SHOT_SIMILAR, FEW_SHOT_COT -> similar(question, 3);
    };
  }

  private synchronized List<LabeledQuestion> similar(String question, int k) {
    if (exampleStore == null) {
      exampleStore = SimpleVectorStore.builder(embeddingModel).build();
      exampleStore.add(examples.stream()
          .map(ex -> new Document(ex.question(), Map.of("intent", ex.intent().name())))
          .toList());
    }
    return exampleStore.similaritySearch(SearchRequest.builder().query(question).topK(k).build())
        .stream()
        .map(d -> new LabeledQuestion(d.getText(), Intent.valueOf((String) d.getMetadata().get("intent"))))
        .toList();
  }
}
