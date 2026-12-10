package com.systemdesign.lld.elevator;

import java.util.List;

class NearestElevatorStrategy implements DispatchStrategy {
    private final int totalFloors;

    public NearestElevatorStrategy(int totalFloors) {
        this.totalFloors = totalFloors;
    }

    @Override
    public Elevator selectElevator(List<Elevator> elevators, int floor, Direction direction) {
        Elevator bestElevator = null;
        int bestScore = -1;

        for (Elevator elevator : elevators) {
            if (elevator.getState() == ElevatorState.OUT_OF_SERVICE) {
                continue;
            }

            int distance = Math.abs(elevator.getCurrentFloor() - floor);
            int score = 0;

            Direction elevatorDir = elevator.getDirection();

            if (elevatorDir == Direction.IDLE) {

                score = totalFloors - distance;
            } else if (elevatorDir == direction) {

                boolean hasPassed;
                if (direction == Direction.UP) {
                    hasPassed = elevator.getCurrentFloor() > floor;
                } else {
                    hasPassed = elevator.getCurrentFloor() < floor;
                }

                if (!hasPassed) {

                    score = totalFloors - distance + totalFloors;
                } else {

                    score = 1;
                }
            } else {

                score = 1;
            }

            if (score > bestScore) {
                bestScore = score;
                bestElevator = elevator;
            }
        }

        if (bestElevator == null) {
            throw new ElevatorException("No available elevator for floor " + floor);
        }

        return bestElevator;
    }
}
