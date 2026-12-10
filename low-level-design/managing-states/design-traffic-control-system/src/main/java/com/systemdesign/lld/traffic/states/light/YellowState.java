package com.systemdesign.lld.traffic;

class YellowState implements SignalState {
    @Override
    public void handle(TrafficLight context) {
        context.setColor(LightColor.YELLOW);

        context.setNextState(new RedState());
    }
}
