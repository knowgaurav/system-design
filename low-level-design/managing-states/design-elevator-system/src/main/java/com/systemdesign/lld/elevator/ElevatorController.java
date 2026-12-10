package com.systemdesign.lld.elevator;

import com.systemdesign.lld.elevator.enums.RequestType;
import com.systemdesign.lld.elevator.exceptions.ElevatorException;
import com.systemdesign.lld.elevator.models.Elevator;
import com.systemdesign.lld.elevator.models.Request;
import com.systemdesign.lld.elevator.observers.ElevatorObserver;
import com.systemdesign.lld.elevator.strategies.DispatchStrategy;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;

public final class ElevatorController {
    private final List<Elevator> cars;
    private final Map<Integer, Set<Integer>> routes = new HashMap<>();
    private final Set<Integer> offline = new HashSet<>();
    private final Map<Integer, Integer> assignments = new HashMap<>();
    private final int top;
    private final DispatchStrategy dispatch;

    public ElevatorController(int count, int top, DispatchStrategy dispatch) {
        if (count < 1) {
            throw new IllegalArgumentException();
        }
        cars = IntStream.range(0, count).mapToObj(i -> new Elevator(top)).toList();
        this.top = top;
        this.dispatch = dispatch;
    }

    public synchronized void route(int id, Set<Integer> stops) {
        if (!cars.get(id).idle()) {
            throw new IllegalStateException("Busy");
        }
        if (!stops.contains(0) || stops.stream().anyMatch(i -> i < 0 || i > top)) {
            throw new IllegalArgumentException();
        }
        routes.put(id, Set.copyOf(stops));
    }

    public synchronized void maintenance(int id, boolean enabled) {
        if (!cars.get(id).idle()) {
            throw new IllegalStateException("Busy");
        }
        if (enabled) {
            offline.add(id);
        } else {
            offline.remove(id);
        }
    }

    public synchronized int call(int floor, boolean vip) {
        if (floor < 0 || floor > top) {
            throw new ElevatorException("Unknown floor");
        }
        int id =
                assignments.computeIfAbsent(
                        floor,
                        f ->
                                IntStream.range(0, cars.size())
                                        .boxed()
                                        .filter(
                                                i ->
                                                        !offline.contains(i)
                                                                && (!routes.containsKey(i)
                                                                        || routes.get(i)
                                                                                .contains(f)))
                                        .min(
                                                Comparator.comparingInt(
                                                        i ->
                                                                dispatch.cost(
                                                                        cars.get(i).floor(),
                                                                        f,
                                                                        cars.get(i).idle())))
                                        .orElseThrow(() -> new IllegalStateException("No route")));
        if (vip) {
            cars.get(id).prioritize(floor);
        } else {
            cars.get(id).request(floor);
        }
        return id;
    }

    public synchronized int floor(int id) {
        return cars.get(id).floor();
    }

    public synchronized void tick() {
        for (int i = 0; i < cars.size(); i++) {
            if (offline.contains(i)) {
                continue;
            }
            var car = cars.get(i);
            if (car.idle() && car.floor() != 0) {
                car.request(0);
            }
            if (car.tick()) {
                assignments.remove(car.floor(), i);
            }
            for (var display : displays) {
                display.show(i, car.floor(), car.direction());
            }
        }
    }

    private final List<ElevatorObserver> displays = new CopyOnWriteArrayList<>();

    public void observe(ElevatorObserver display) {
        displays.add(display);
    }

    public synchronized int dispatch(Request request) {
        return call(request.floor().level(), request.type() == RequestType.PRIORITY);
    }
}
