package com.systemdesign.lld.traffic;

import com.systemdesign.lld.traffic.enums.LightColor;

/** A two-axis intersection with a clearance interval after each yellow light. */
public final class IntersectionController {
    private final int green, yellow, clearance;
    private boolean northSouth = true;
    private LightColor phase = LightColor.GREEN;
    private int remaining;

    public IntersectionController(int green, int yellow, int clearance) {
        if (Math.min(green, Math.min(yellow, clearance)) < 1) {
            throw new IllegalArgumentException("Durations must be positive");
        }
        this.green = green;
        this.yellow = yellow;
        this.clearance = clearance;
        remaining = green;
    }

    public synchronized LightColor northSouth() {
        return northSouth ? phase : LightColor.RED;
    }

    public synchronized LightColor eastWest() {
        return northSouth ? LightColor.RED : phase;
    }

    public synchronized int remaining() {
        return remaining;
    }

    public synchronized void tick() {
        if (--remaining > 0) {
            return;
        }
        switch (phase) {
            case GREEN -> {
                phase = LightColor.YELLOW;
                remaining = yellow;
            }
            case YELLOW -> {
                phase = LightColor.RED;
                remaining = clearance;
            }
            case RED -> {
                northSouth = !northSouth;
                phase = LightColor.GREEN;
                remaining = green;
            }
        }
    }

    public synchronized void endGreen() {
        if (phase == LightColor.GREEN) {
            remaining = 1;
        }
    }

    public synchronized void startGreen(boolean axis, int ticks) {
        if (phase != LightColor.GREEN || ticks < 1) {
            throw new IllegalStateException();
        }
        northSouth = axis;
        remaining = ticks;
    }

    public synchronized boolean axis() {
        return northSouth;
    }
}
