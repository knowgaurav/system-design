package com.systemdesign.lld.inventory;

import com.systemdesign.lld.inventory.extensions.Sourcing;
import com.systemdesign.lld.inventory.observers.LowStockAlertObserver;

public final class InventoryDemo {
    public static void main(String[] args) throws Exception {
        var net = new InventoryManagementSystem(5, 20, Sourcing.MOST_STOCK);
        net.receive("North", "pen", 7);
        net.transfer("West", "pen", 4);
        System.out.println(net.history("pen"));
        System.out.println(net.reorders());

        var alerts = new LowStockAlertObserver();
        net.observe(alerts);
        net.notifySuppliers();
        System.out.println(alerts.next());
    }
}
