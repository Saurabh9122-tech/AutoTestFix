package com.autotestfix.samples.offbyonebug;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ListSumTest {

    @Test
    void sumsAllElements() {
        ListSum listSum = new ListSum();
        assertEquals(15, listSum.sum(new int[] {1, 2, 3, 4, 5}));
    }

    @Test
    void sumsSingleElement() {
        ListSum listSum = new ListSum();
        assertEquals(10, listSum.sum(new int[] {10}));
    }

    @Test
    void emptyArraySumsToZero() {
        ListSum listSum = new ListSum();
        assertEquals(0, listSum.sum(new int[] {}));
    }
}
