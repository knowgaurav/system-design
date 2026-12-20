package com.systemdesign.lld.meetings;

import java.util.List;

class FirstAvailableStrategy implements RoomSelectionStrategy {
    @Override
    public Room selectRoom(List<Room> availableRooms, int requiredCapacity) {
        return availableRooms.isEmpty() ? null : availableRooms.get(0);
    }
}
