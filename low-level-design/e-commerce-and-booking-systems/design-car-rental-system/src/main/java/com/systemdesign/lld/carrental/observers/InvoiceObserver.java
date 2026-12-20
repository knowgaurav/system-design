package com.systemdesign.lld.carrental;

class InvoiceObserver implements RentalObserver {
    @Override
    public void onReservationCreated(Reservation reservation) {

    }

    @Override
    public void onVehiclePickedUp(Reservation reservation) {

    }

    @Override
    public void onVehicleReturned(Reservation reservation, Bill bill) {
        System.out.println("[Invoice] Invoice generated for " + reservation.getId()
            + ": Base=$" + String.format("%.2f", bill.getBaseCost())
            + ", Equipment=$" + String.format("%.2f", bill.getEquipmentCost())
            + ", Late Fee=$" + String.format("%.2f", bill.getLateFee())
            + ", Total=$" + String.format("%.2f", bill.getTotalCost()));
    }
}
