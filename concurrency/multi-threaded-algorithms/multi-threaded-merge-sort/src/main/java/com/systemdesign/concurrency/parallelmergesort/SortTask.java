package com.systemdesign.concurrency.parallelmergesort;

import java.io.Serial;
import java.util.Arrays;
import java.util.concurrent.RecursiveAction;

final class SortTask extends RecursiveAction {
    @Serial
    private static final long serialVersionUID = 1L;
    private final int[] values;
    private final int[] scratch;
    private final int lo;
    private final int hi;
    private final int cutoff;

    SortTask(int[] values, int[] scratch, int lo, int hi, int cutoff) {
        this.values = values;
        this.scratch = scratch;
        this.lo = lo;
        this.hi = hi;
        this.cutoff = cutoff;
    }

    @Override
    protected void compute() {
        if (hi - lo <= cutoff) {
            Arrays.sort(values, lo, hi);
            return;
        }
        int mid = lo + (hi - lo) / 2;
        invokeAll(new SortTask(values, scratch, lo, mid, cutoff),
                  new SortTask(values, scratch, mid, hi, cutoff));
        if (values[mid - 1] <= values[mid]) return;
        int left = lo;
        int right = mid;
        for (int dest = lo; dest < hi; dest++) {
            boolean takeLeft = right == hi || (left < mid && values[left] <= values[right]);
            scratch[dest] = takeLeft ? values[left++] : values[right++];
        }
        System.arraycopy(scratch, lo, values, lo, hi - lo);
    }
}
