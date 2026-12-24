package com.devcalost.llmapp.intent;
/*
* COT:  instead of asking the model for just the answer, ask it to show its reasoning steps first.
* FEW_SHORT: gives it examples first.
 * ZERO_SHORT: gives the model a task and nothing else.
* */
public enum ClassifierMode {
  ZERO_SHOT, FEW_SHOT_RANDOM, FEW_SHOT_SIMILAR, FEW_SHOT_COT
}