package com.systemdesign.lld.snakeandladder.extensions;

import java.util.Map;
import java.util.Random;

@FunctionalInterface
public interface Placement {
    Map<Integer, Integer> jumps(int finish, Random random);
}
