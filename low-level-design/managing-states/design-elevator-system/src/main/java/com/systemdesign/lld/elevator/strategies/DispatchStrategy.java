package com.systemdesign.lld.elevator;

import java.util.List;

interface DispatchStrategy {
    Elevator selectElevator(List<Elevator> elevators, int floor, Direction direction);
}
