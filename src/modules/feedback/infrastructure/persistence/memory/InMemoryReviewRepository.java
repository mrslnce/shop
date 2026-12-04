package modules.feedback.infrastructure.persistence.memory;

import modules.feedback.domain.entity.Review;
import modules.feedback.domain.repository.ReviewRepository;
import shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.UUID;

public final class InMemoryReviewRepository extends MemoryStore<UUID, Review> implements ReviewRepository {
    public InMemoryReviewRepository() { super(v -> v); }
    @Override public List<Review> findAll() { return all(); }
    @Override public void save(Review value) { put(value.id(), value); }
}
