package com.devcalost.llmapp;

import org.springframework.boot.SpringApplication;

public class TestLlmAppApplication {

  public static void main(String[] args) {
    SpringApplication.from(LlmAppApplication::main).with(TestcontainersConfiguration.class).run(args);
  }

}
