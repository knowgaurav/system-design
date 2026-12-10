package com.systemdesign.lld.elevator;

public class ElevatorSystemTest {
    public static void main(String[] args) throws Exception {
        if (!ElevatorSystemTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var door = new Door();
        assert !door.isOpen();
        door.open();
        assert door.getState() == DoorState.OPEN;
        door.close();
        assert door.getState() == DoorState.CLOSED;
        System.out.println("Passed — Door state transitions");
    }
}
