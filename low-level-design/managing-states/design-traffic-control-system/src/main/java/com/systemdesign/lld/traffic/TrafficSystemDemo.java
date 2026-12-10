package com.systemdesign.lld.traffic;

import com.systemdesign.lld.traffic.extensions.Timing;
import com.systemdesign.lld.traffic.observer.CentralMonitor;

public final class TrafficSystemDemo {
    public static void main(String[] args) throws Exception {
        var lights = new TrafficControlSystem(8, 2, 2, Timing.ADAPTIVE);
        lights.observe(System.out::println);
        lights.pedestrian();
        lights.emergency(false);
        for (int i = 0; i < 9; i++) {
            lights.tick();
        }

        var monitor = new CentralMonitor();
        lights.observe(monitor);
        lights.tick();
        System.out.println(monitor.last());
    }
}
