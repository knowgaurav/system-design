package com.systemdesign.lld.elevator;

interface ElevatorObserver {
    void onElevatorStateChanged(int elevatorId, int floor, Direction direction);
}
