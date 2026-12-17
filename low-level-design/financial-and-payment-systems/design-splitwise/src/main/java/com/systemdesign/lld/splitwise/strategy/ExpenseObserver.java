package com.systemdesign.lld.splitwise;

interface ExpenseObserver {
    void onExpenseAdded(Expense expense);
    void onSettlement(String fromUserId, String toUserId, double amount);
}
