package ir.ac.store.modules.feedback.infrastructure.persistence.memory;

import ir.ac.store.modules.feedback.domain.entity.Review;
import ir.ac.store.modules.feedback.domain.repository.ReviewRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.UUID;

public final class InMemoryReviewRepository extends MemoryStore<UUID, Review> implements ReviewRepository {
    public InMemoryReviewRepository() { super(v -> v); }
    @Override public List<Review> findAll() { return all(); }
    @Override public void save(Review value) { put(value.id(), value); }
}
