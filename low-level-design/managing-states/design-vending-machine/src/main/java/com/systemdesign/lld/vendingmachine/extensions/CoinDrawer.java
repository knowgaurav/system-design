package com.systemdesign.lld.vendingmachine.extensions;

import java.util.Map;
import java.util.TreeMap;

public final class CoinDrawer {
    private final Map<Integer, Integer> coins = new TreeMap<>();

    public synchronized void add(int value, int count) {
        if (value <= 0 || count <= 0) {
            throw new IllegalArgumentException("Invalid coins");
        }
        coins.merge(value, count, Math::addExact);
    }

    public synchronized Map<Integer, Integer> take(int amount) {
        if (amount < 0 || amount > 100000) {
            throw new IllegalArgumentException("Change outside drawer range");
        }
        int[] last = new int[amount + 1];
        for (var entry : coins.entrySet()) {
            int coin = entry.getKey();
            for (int used = 0; used < Math.min(entry.getValue(), amount / coin); used++) {
                for (int sum = amount; sum >= coin; sum--) {
                    if (last[sum] == 0 && (sum == coin || last[sum - coin] != 0)) {
                        last[sum] = coin;
                    }
                }
            }
        }
        if (amount != 0 && last[amount] == 0) {
            throw new IllegalStateException("Exact change required");
        }
        Map<Integer, Integer> result = new TreeMap<>();
        for (int sum = amount; sum > 0; sum -= last[sum]) {
            result.merge(last[sum], 1, Integer::sum);
        }
        result.forEach((c, n) -> coins.merge(c, -n, Integer::sum));
        return Map.copyOf(result);
    }
}
