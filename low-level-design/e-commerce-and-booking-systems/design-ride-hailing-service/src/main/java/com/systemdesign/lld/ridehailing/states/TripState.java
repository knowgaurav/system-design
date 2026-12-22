package com.systemdesign.lld.ridehailing;

interface TripState {
    TripStatus getStatus();
    void assign(Trip trip, Driver driver);
    void start(Trip trip);
    void end(Trip trip);
}
