package com.systemdesign.lld.elevator.models;

import com.systemdesign.lld.elevator.enums.Direction;

import java.util.TreeSet;

/** Each tick either services a floor or travels one level towards a pending stop. */
public final class Elevator {
    private final int top;
    private final TreeSet<Integer> stops = new TreeSet<>();
    private int floor;
    private Direction direction = Direction.IDLE;

    public Elevator(int top) {
        if (top < 1) {
            throw new IllegalArgumentException("Missing levels");
        }
        this.top = top;
    }

    public synchronized int floor() {
        return floor;
    }

    public synchronized Direction direction() {
        return direction;
    }

    public synchronized void request(int level) {
        if (level < 0 || level > top) {
            throw new IllegalArgumentException("Invalid floor");
        }
        stops.add(level);
    }

    /** Returns true when doors open. */
    public synchronized boolean tick() {
        if (priority != null && floor != priority) {
            direction = priority > floor ? Direction.UP : Direction.DOWN;
            floor += priority > floor ? 1 : -1;
            return false;
        }
        priority = null;
        if (stops.remove(floor)) {
            if (stops.isEmpty()) {
                direction = Direction.IDLE;
            }
            return true;
        }
        if (stops.isEmpty()) {
            return false;
        }
        if (stops.last() < floor) {
            direction = Direction.DOWN;
        } else if (stops.first() > floor || direction == Direction.IDLE) {
            direction = Direction.UP;
        }
        floor += direction == Direction.UP ? 1 : -1;
        return false;
    }

    private Integer priority;

    public synchronized boolean idle() {
        return stops.isEmpty();
    }

    public synchronized void prioritize(int level) {
        request(level);
        priority = level;
    }
}
