package com.systemdesign.lld.carrental;

import com.systemdesign.lld.carrental.models.Location;

import java.time.LocalDate;

public final class CarRentalDemo {
    public static void main(String[] args) throws Exception {
        var fleet = new CarRentalSystem();
        fleet.register("A", 2000);
        var hub = new Location("North");
        fleet.transfer("A", hub);
        var r = fleet.book("A", "Lee", LocalDate.EPOCH, LocalDate.EPOCH.plusDays(1));
        fleet.pickup(r.id(), hub, LocalDate.EPOCH);
        System.out.println(
                fleet.finish(
                        r.id(), new Location("South"), new CarRentalSystem.Damage("scratch", 200)));
        System.out.println(fleet.points("Lee"));
    }
}
