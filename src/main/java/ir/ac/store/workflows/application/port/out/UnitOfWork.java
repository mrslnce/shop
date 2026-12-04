package ir.ac.store.workflows.application.port.out;

import java.util.function.Supplier;

/** Atomically commits local changes, or restores every participant on failure. */
public interface UnitOfWork {
    <T> T execute(Supplier<T> operation);
}
