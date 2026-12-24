package com.devcalost.llmapp.rag;

/** One numbered source that the answer used. */
public record Citation(int n, String source, String title) {}