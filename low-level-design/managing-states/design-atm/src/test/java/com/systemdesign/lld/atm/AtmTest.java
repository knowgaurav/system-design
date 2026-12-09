package com.systemdesign.lld.atm;

import com.systemdesign.lld.atm.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.atm.core.ATM;
import com.systemdesign.lld.atm.core.BankService;
import com.systemdesign.lld.atm.extensions.AccountProvider;

import java.util.concurrent.atomic.AtomicInteger;

public final class AtmTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("cashAndBalance", AtmTest::cashAndBalance);
        run("ejectAfterFailures", AtmTest::ejectAfterFailures);
        run("declinedWithdrawal", AtmTest::declinedWithdrawal);
        run("pendingCheck", AtmTest::pendingCheck);
        run("persistentBlock", AtmTest::persistentBlock);
        run("sharedFunds", ConcurrencyDemo::sharedFunds);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void cashAndBalance() {
        var account =
                new AccountProvider.Account() {
                    long funds = 100;

                    public long balance() {
                        return funds;
                    }

                    public boolean debit(int amount) {
                        if (amount > funds) {
                            return false;
                        }
                        funds -= amount;
                        return true;
                    }

                    public void credit(int amount) {
                        funds += amount;
                    }
                };
        var atm = new ATM((card, pin) -> account, 20, 2);
        atm.insert("abc");
        assertThrows(IllegalStateException.class, () -> atm.balance());
        if (!(atm.verify("1234"))) {
            throw new AssertionError("atm.verify(\"1234\")");
        }
        assertThrows(IllegalArgumentException.class, () -> atm.withdraw(21));
        assertThrows(IllegalStateException.class, () -> atm.withdraw(60));
        if (!(atm.withdraw(40) == 2)) {
            throw new AssertionError("atm.withdraw(40)==2");
        }
        atm.deposit(1);
        if (!(atm.balance() == 80)) {
            throw new AssertionError("atm.balance()==80");
        }
        atm.eject();
        assertThrows(IllegalStateException.class, () -> atm.withdraw(20));
    }

    private static void ejectAfterFailures() {
        var atm = new ATM((card, pin) -> null, 10, 1);
        atm.insert("abc");
        for (int i = 0; i < 3; i++) {
            atm.verify("bad");
        }
        assertThrows(IllegalStateException.class, () -> atm.verify("bad"));
        atm.insert("another");
    }

    private static void declinedWithdrawal() {
        var attempts = new AtomicInteger();
        var account =
                new AccountProvider.Account() {
                    public long balance() {
                        return 0;
                    }

                    public boolean debit(int amount) {
                        attempts.incrementAndGet();
                        return false;
                    }

                    public void credit(int amount) {
                        throw new AssertionError();
                    }
                };
        var atm = new ATM((card, pin) -> account, 50, 1);
        atm.insert("member");
        atm.verify("ok");
        assertThrows(IllegalStateException.class, () -> atm.withdraw(50));
        assertThrows(IllegalStateException.class, () -> atm.withdraw(50));
        if (!(attempts.get() == 2)) {
            throw new AssertionError("attempts.get()==2");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void pendingCheck() {
        var bank = new BankService((card, pin) -> true);
        var account = bank.open("A", 0);
        var atm = new ATM(bank, 20, 1);
        atm.insert("A");
        atm.verify("demo");
        atm.depositCheck("C", 100);
        check(atm.balance() == 0, "atm.balance()==0");
        account.clear("C");
        assertThrows(IllegalStateException.class, () -> account.clear("C"));
        check(atm.balance() == 100, "atm.balance()==100");
    }

    private static void persistentBlock() {
        var bank = new BankService((card, pin) -> pin.equals("ok"));
        bank.open("A", 50);
        for (int i = 0; i < 3; i++) {
            bank.authenticate("A", "bad");
        }
        check(
                bank.blocked("A") && bank.authenticate("A", "ok") == null,
                "bank.blocked(\"A\")&&bank.authenticate(\"A\",\"ok\")==null");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
