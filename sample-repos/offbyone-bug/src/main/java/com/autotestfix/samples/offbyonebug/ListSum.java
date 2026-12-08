package com.autotestfix.samples.offbyonebug;

public class ListSum {
    // BUG: "i < values.length - 1" stops one element early.
    public int sum(int[] values) {
        int total = 0;
        for (int i = 0; i < values.length - 1; i++) {
            total += values[i];
        }
        return total;
    }
}
