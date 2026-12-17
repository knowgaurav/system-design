package com.systemdesign.lld.splitwise;

import com.systemdesign.lld.splitwise.entities.Expense;
import com.systemdesign.lld.splitwise.entities.Group;
import com.systemdesign.lld.splitwise.entities.Split;
import com.systemdesign.lld.splitwise.enums.SplitType;
import com.systemdesign.lld.splitwise.exceptions.GroupNotFoundException;
import com.systemdesign.lld.splitwise.exceptions.UserNotFoundException;
import com.systemdesign.lld.splitwise.strategy.EqualSplitStrategy;
import com.systemdesign.lld.splitwise.strategy.ExactSplitStrategy;
import com.systemdesign.lld.splitwise.strategy.ExpenseObserver;
import com.systemdesign.lld.splitwise.strategy.PercentageSplitStrategy;
import com.systemdesign.lld.splitwise.strategy.SplitStrategy;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public final class SplitwiseService {
    private final Map<Group, BalanceSheet> ledgers = new ConcurrentHashMap<>();
    private final List<ExpenseObserver> listeners = new CopyOnWriteArrayList<>();

    public void observe(ExpenseObserver o) {
        listeners.add(o);
    }

    public BalanceSheet create(Group g) {
        return ledgers.computeIfAbsent(g, k -> new BalanceSheet());
    }

    public void add(
            Group group, String payer, long total, List<? extends Split> parts, SplitType type) {
        var ledger = ledgers.get(group);
        if (ledger == null) {
            throw new GroupNotFoundException(group.name());
        }
        var weights = parts.stream().collect(Collectors.toMap(Split::user, Split::value));
        if (!group.users().contains(payer) || !group.users().containsAll(weights.keySet())) {
            throw new UserNotFoundException("Unknown member");
        }
        SplitStrategy strategy =
                switch (type) {
                    case EQUAL -> new EqualSplitStrategy();
                    case EXACT -> new ExactSplitStrategy();
                    case PERCENTAGE -> new PercentageSplitStrategy();
                };
        var expense = new Expense(payer, strategy.shares(total, weights));
        ledger.expense(payer, expense.shares());
        listeners.forEach(o -> o.onEvent(expense));
    }
}
