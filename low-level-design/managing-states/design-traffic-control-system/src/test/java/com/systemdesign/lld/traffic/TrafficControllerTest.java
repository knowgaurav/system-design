package com.systemdesign.lld.traffic;

public class TrafficControllerTest {
    public static void main(String[] args) throws Exception {
        if (!TrafficControllerTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var light = new TrafficLight(1, Direction.NORTH);
        assert light.getCurrentColor() == LightColor.RED;
        light.startGreen();
        assert light.getCurrentColor() == LightColor.GREEN;
        light.transition();
        assert light.getCurrentColor() == LightColor.YELLOW;
        light.transition();
        assert light.getCurrentColor() == LightColor.RED;
        System.out.println("Passed — Light cycle from red back to red");
    }
}
