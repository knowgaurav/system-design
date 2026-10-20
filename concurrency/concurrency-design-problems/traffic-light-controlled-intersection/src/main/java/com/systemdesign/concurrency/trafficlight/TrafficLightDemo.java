package com.systemdesign.concurrency.trafficlight;

public final class TrafficLightDemo {
    public static void main(String[] args) throws Exception {
        var light = new TrafficLight();
        for (int road : new int[] {1, 2, 2, 1}) {
            light.carArrived(road, () -> System.out.println("Green " + road),
                    () -> System.out.println("Cross " + road));
        }
    }
}
