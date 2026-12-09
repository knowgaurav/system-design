package com.systemdesign.lld.vendingmachine;

import com.systemdesign.lld.vendingmachine.entities.Inventory;
import com.systemdesign.lld.vendingmachine.entities.Item;
import com.systemdesign.lld.vendingmachine.enums.Coin;

public final class VendingMachineDemo {
    public static void main(String[] args) throws Exception {
        var machine = new VendingMachine();
        machine.stock("Nuts", 94, 2);
        machine.loadCoins(4, 1);
        machine.loadCoins(3, 2);
        machine.select("Nuts");
        machine.insert(100);
        System.out.println("Coins returned = " + machine.dispenseCoins());
        machine.select("Nuts");
        System.out.println(machine.payByCard(price -> price < 100));
        System.out.println("Restock = " + machine.drainAlerts());

        new Inventory().refill(machine, new Item("Mint", 10), 1);
        machine.select("Mint");
        machine.insert(Coin.DIME);
        System.out.println(machine.dispense());
    }
}
