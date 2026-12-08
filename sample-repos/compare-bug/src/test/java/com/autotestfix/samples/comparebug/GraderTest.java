package com.autotestfix.samples.comparebug;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GraderTest {

    @Test
    void scoreAboveThresholdPasses() {
        Grader grader = new Grader();
        assertTrue(grader.isPassing(75));
    }

    @Test
    void boundaryScoreShouldPass() {
        Grader grader = new Grader();
        assertTrue(grader.isPassing(60));
    }

    @Test
    void scoreBelowThresholdFails() {
        Grader grader = new Grader();
        assertFalse(grader.isPassing(40));
    }
}
