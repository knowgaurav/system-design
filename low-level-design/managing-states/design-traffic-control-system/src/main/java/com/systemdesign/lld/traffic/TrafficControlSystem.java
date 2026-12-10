package com.systemdesign.lld.traffic;

import com.systemdesign.lld.traffic.enums.Direction;
import com.systemdesign.lld.traffic.enums.LightColor;
import com.systemdesign.lld.traffic.extensions.Timing;
import com.systemdesign.lld.traffic.observer.TrafficObserver;
import com.systemdesign.lld.traffic.states.intersection.EastWestGreenState;
import com.systemdesign.lld.traffic.states.intersection.NorthSouthGreenState;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class TrafficControlSystem {
    public record Lights(LightColor north, LightColor east, boolean walk) {}

    private final IntersectionController controller;
    private final int green;
    private final Timing timing;
    private final List<TrafficObserver> listeners = new CopyOnWriteArrayList<>();
    private Boolean emergency;
    private int north, east, walk;
    private boolean crossing;

    public TrafficControlSystem(int g, int y, int c, Timing timing) {
        controller = new IntersectionController(g, y, c);
        green = g;
        this.timing = timing;
    }

    public void observe(TrafficObserver listener) {
        listeners.add(listener);
    }

    public synchronized void emergency(boolean axis) {
        emergency = axis;
        controller.endGreen();
    }

    public synchronized void pedestrian() {
        crossing = true;
    }

    public synchronized void sensors(int n, int e) {
        if (n < 0 || e < 0) {
            throw new IllegalArgumentException();
        }
        north = n;
        east = e;
    }

    public synchronized Lights state() {
        return new Lights(controller.northSouth(), controller.eastWest(), walk > 0);
    }

    public void tick() {
        Lights event;
        synchronized (this) {
            var before = state();
            boolean red = before.north() == LightColor.RED && before.east() == LightColor.RED;
            if (red && crossing && walk == 0) {
                walk = 3;
                crossing = false;
            } else if (walk > 0) {
                walk--;
            } else {
                controller.tick();
                if (red
                        && (controller.northSouth() == LightColor.GREEN
                                || controller.eastWest() == LightColor.GREEN)) {
                    boolean axis = emergency == null ? controller.axis() : emergency;
                    emergency = null;
                    int duration = timing.duration(green, axis ? north : east);
                    if (axis) {
                        new NorthSouthGreenState(duration).activate(controller);
                    } else {
                        new EastWestGreenState(duration).activate(controller);
                    }
                }
            }
            event = state();
        }
        listeners.forEach(l -> l.accept(event));
    }

    public synchronized void emergency(Direction direction) {
        emergency(direction == Direction.NORTH_SOUTH);
    }
}
