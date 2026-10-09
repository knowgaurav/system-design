package com.systemdesign.concurrency.barbershop;

import java.util.Optional;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public final class BarberShop implements AutoCloseable {
    private final ThreadPoolExecutor barbers;

    public BarberShop(int chairs, int workers) {
        if (chairs < 1 || workers < 1) throw new IllegalArgumentException();
        barbers = new ThreadPoolExecutor(workers, workers, 0, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(chairs), Thread.ofVirtual().factory());
    }

    public Optional<Future<?>> visit(Runnable haircut) {
        try {
            return Optional.of(barbers.submit(haircut));
        } catch (RejectedExecutionException fullOrClosed) {
            return Optional.empty();
        }
    }

    @Override
    public void close() {
        barbers.close();
    }
}
