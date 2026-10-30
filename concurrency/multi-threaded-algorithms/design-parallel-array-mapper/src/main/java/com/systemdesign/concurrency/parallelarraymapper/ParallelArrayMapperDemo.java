package com.systemdesign.concurrency.parallelarraymapper;

import java.util.Arrays;

public final class ParallelArrayMapperDemo {
    public static void main(String[] args) throws Exception {
        int[] result = new ParallelArrayMapper().map(new int[] {4, 1, 3}, 2, x -> x * x);
        System.out.println(Arrays.toString(result));
    }
}
