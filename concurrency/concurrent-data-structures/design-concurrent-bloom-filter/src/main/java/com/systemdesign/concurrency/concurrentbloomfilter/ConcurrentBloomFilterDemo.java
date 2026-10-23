package com.systemdesign.concurrency.concurrentbloomfilter;

public final class ConcurrentBloomFilterDemo {
    public static void main(String[] args) throws Exception {
        var filter = new ConcurrentBloomFilter(1024, 4);
        filter.add("pear");
        System.out.println(filter.mightContain("pear"));
        filter.clear();
        System.out.println(filter.mightContain("pear"));
    }
}
