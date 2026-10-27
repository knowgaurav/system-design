package com.systemdesign.concurrency.parallelmergesort;

import java.util.Arrays;

public final class ParallelMergeSortDemo {
    public static void main(String[] args) throws Exception {
        int[] input = {8, -1, 4, 4, 2, 0, 7};
        ParallelMergeSort.sort(input, 3, 2);
        System.out.println(Arrays.toString(input));
    }
}
