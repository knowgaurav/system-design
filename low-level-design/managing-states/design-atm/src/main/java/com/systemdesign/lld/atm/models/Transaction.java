package com.systemdesign.lld.atm.models;

import com.systemdesign.lld.atm.enums.TransactionType;

public record Transaction(TransactionType type, int amount, long balance) {}
