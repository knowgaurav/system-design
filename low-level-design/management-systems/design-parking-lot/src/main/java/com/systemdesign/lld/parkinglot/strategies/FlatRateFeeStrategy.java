package com.systemdesign.lld.parkinglot;

class FlatRateFeeStrategy implements FeeStrategy {
    private final double flatRate;

    public FlatRateFeeStrategy(double flatRate) {
        this.flatRate = flatRate;
    }

    @Override
    public double calculateFee(ParkingTicket ticket) {
        return flatRate;
    }
}
