package com.systemdesign.lld.library.entities;

import java.time.LocalDate;

public record Loan(BookCopy copy, String member, LocalDate borrowed, LocalDate due) {}
