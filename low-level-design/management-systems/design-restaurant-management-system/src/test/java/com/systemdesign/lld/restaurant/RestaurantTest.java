package com.systemdesign.lld.restaurant;

public class RestaurantTest {
    public static void main(String[] args) throws Exception {
        if (!RestaurantTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var table = new Table(1, 4);
        assert table.getStatus() == TableStatus.AVAILABLE;
        table.setStatus(TableStatus.OCCUPIED);
        assert table.getStatus() == TableStatus.OCCUPIED;
        assert table.getCapacity() == 4;
        System.out.println("Passed — Table occupancy and capacity");
    }
}
