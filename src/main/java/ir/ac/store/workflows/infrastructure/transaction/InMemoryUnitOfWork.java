package ir.ac.store.workflows.infrastructure.transaction;

import ir.ac.store.shared.infrastructure.memory.SnapshotResource;
import ir.ac.store.workflows.application.port.out.UnitOfWork;
import java.util.List;
import java.util.function.Supplier;

/** In-process rollback for the documented single-threaded, volatile runtime. */
public final class InMemoryUnitOfWork implements UnitOfWork {
    private final List<SnapshotResource> resources;
    public InMemoryUnitOfWork(List<SnapshotResource> resources) { this.resources = List.copyOf(resources); }
    @Override public <T> T execute(Supplier<T> operation) {
        List<Object> checkpoints = resources.stream().map(SnapshotResource::checkpoint).toList();
        try { return operation.get(); }
        catch (RuntimeException | Error failure) {
            for (int i = resources.size() - 1; i >= 0; i--) {
                try { resources.get(i).restore(checkpoints.get(i)); }
                catch (RuntimeException | Error rollbackFailure) { failure.addSuppressed(rollbackFailure); }
            }
            throw failure;
        }
    }
}
