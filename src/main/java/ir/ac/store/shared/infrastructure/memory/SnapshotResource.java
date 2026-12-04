package ir.ac.store.shared.infrastructure.memory;


/** Internal transaction participant; never a domain or module API contract. */
public interface SnapshotResource {
    Object checkpoint();
    void restore(Object checkpoint);
}
