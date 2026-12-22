package com.systemdesign.lld.ridehailing;

interface PricingStrategy {
    double calculateFare(Location pickup, Location dropoff, RideType rideType);
}
