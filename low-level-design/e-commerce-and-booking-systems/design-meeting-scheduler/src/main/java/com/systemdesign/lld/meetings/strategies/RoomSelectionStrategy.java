package com.systemdesign.lld.meetings;

import java.util.List;

interface RoomSelectionStrategy {
    Room selectRoom(List<Room> availableRooms, int requiredCapacity);
}
