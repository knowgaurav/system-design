package com.systemdesign.lld.traffic;

class GreenState implements SignalState {
    @Override
    public void handle(TrafficLight context) {
        context.setColor(LightColor.GREEN);

        context.setNextState(new YellowState());
    }
}
