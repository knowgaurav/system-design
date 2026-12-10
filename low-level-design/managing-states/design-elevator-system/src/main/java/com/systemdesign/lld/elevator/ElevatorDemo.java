package com.systemdesign.lld.elevator;

import com.systemdesign.lld.elevator.enums.RequestType;
import com.systemdesign.lld.elevator.models.Floor;
import com.systemdesign.lld.elevator.models.Request;
import com.systemdesign.lld.elevator.observers.Display;
import com.systemdesign.lld.elevator.strategies.DispatchStrategy;

import java.util.Set;

public final class ElevatorDemo {
    public static void main(String[] args) throws Exception {
        var fleet = new ElevatorController(2, 12, DispatchStrategy.NEAREST);
        fleet.route(0, Set.of(0, 10, 12));
        System.out.println("Local car = " + fleet.call(3, false));
        System.out.println("Express car = " + fleet.call(12, true));

        var display = new Display();
        fleet.observe(display);
        fleet.dispatch(new Request(new Floor(8), RequestType.HALL));
        fleet.tick();
        System.out.println(display.at(0));
    }
}
