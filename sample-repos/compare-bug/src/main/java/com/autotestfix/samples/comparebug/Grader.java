package com.autotestfix.samples.comparebug;

public class Grader {
    // BUG: a score of exactly 60 should pass. ">" excludes the boundary; it should be ">=".
    public boolean isPassing(int score) {
        return score > 60;
    }
}
