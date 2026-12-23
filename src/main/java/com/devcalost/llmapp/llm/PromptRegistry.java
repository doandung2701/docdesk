package com.devcalost.llmapp.llm;

import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.util.Map;
@Component
public class PromptRegistry {
  private final ResourceLoader resourceLoader;

  public PromptRegistry(ResourceLoader resourceLoader) {
    this.resourceLoader = resourceLoader;
  }

  public String render(String name, String version, Map<String, Object> vars) {
    Resource file = resourceLoader.getResource("classpath:prompts/" + name + "/" + version + ".st");
    return new PromptTemplate(file).render(vars);
  }
}

