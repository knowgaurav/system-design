package com.systemdesign.lld.atm;

import com.systemdesign.lld.atm.core.ATM;
import com.systemdesign.lld.atm.core.BankService;
import com.systemdesign.lld.atm.core.CashDispenser;
import com.systemdesign.lld.atm.enums.Denomination;
import com.systemdesign.lld.atm.handlers.DenominationHandler;
import com.systemdesign.lld.atm.models.Card;

public final class ATMDemo {
    public static void main(String[] args) throws Exception {
        var bank = new BankService((card, pin) -> true);
        var account = bank.open("A", 200);
        var atm = new ATM(bank, 20, 20);
        atm.insert("A");
        atm.verify("demo");
        atm.fastCash(100);
        atm.depositCheck("C", 50);
        System.out.println("Available before clearing = " + atm.balance());
        account.clear("C");
        System.out.println("After clearing = " + atm.balance());

        var cash = new DenominationHandler(new CashDispenser());
        cash.load(Denomination.FIFTY, 3);
        System.out.println(atm.withdraw(new Card("A"), 50, cash));
    }
}
