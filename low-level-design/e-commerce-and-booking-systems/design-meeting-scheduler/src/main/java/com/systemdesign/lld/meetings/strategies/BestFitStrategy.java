package com.systemdesign.lld.meetings;

import java.util.Comparator;
import java.util.List;

class BestFitStrategy implements RoomSelectionStrategy {
    @Override
    public Room selectRoom(List<Room> availableRooms, int requiredCapacity) {
        return availableRooms.stream()
            .min(Comparator.comparingInt(Room::getCapacity))
            .orElse(null);
    }
}
