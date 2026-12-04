package com.paynestsystem.app.providers;

import java.util.concurrent.atomic.AtomicBoolean;

import com.paynestsystem.app.domain.Transaction;

/**
 * Shared base for payment providers. Subclasses implement
 * {@link #process(Transaction)}; this class supplies a runtime availability
 * toggle used by {@link #isAvailable()} and by subclasses to short-circuit.
 */
public abstract class BasePaymentProvider implements PaymentProvider {

    private final AtomicBoolean available = new AtomicBoolean(true);

    @Override
    public abstract boolean process(Transaction transaction);

    /** Runtime availability toggle — useful for demos and tests. */
    public void setAvailable(boolean up) {
        available.set(up);
    }

    @Override
    public boolean isAvailable() {
        return available.get();
    }
}

