package ir.ac.store.modules.feedback.infrastructure.persistence.memory;

import ir.ac.store.modules.feedback.domain.entity.Rating;
import ir.ac.store.modules.feedback.domain.repository.RatingRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.UUID;

public final class InMemoryRatingRepository extends MemoryStore<InMemoryRatingRepository.Key, Rating> implements RatingRepository {
    record Key(UUID customerId, UUID productId) { }
    public InMemoryRatingRepository() { super(value -> value); }
    @Override public void save(Rating rating) { put(new Key(rating.customerId(), rating.productId()), rating); }
    @Override public List<Rating> findByProductId(UUID productId) {
        return all().stream().filter(r -> r.productId().equals(productId)).toList();
    }
}
