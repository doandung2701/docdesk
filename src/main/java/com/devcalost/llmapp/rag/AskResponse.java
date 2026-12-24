package com.devcalost.llmapp.rag;

import java.util.List;

public record AskResponse(String answer, List<Citation> citations, String standaloneQuestion) {}