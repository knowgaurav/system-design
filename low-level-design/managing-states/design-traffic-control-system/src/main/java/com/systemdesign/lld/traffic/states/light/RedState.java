package com.systemdesign.lld.traffic;

class RedState implements SignalState {
    @Override
    public void handle(TrafficLight context) {
        context.setColor(LightColor.RED);

        context.setNextState(new RedState());
    }
}
