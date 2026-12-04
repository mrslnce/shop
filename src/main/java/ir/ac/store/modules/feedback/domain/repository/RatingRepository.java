package ir.ac.store.modules.feedback.domain.repository;

import ir.ac.store.modules.feedback.domain.entity.Rating;
import java.util.List;
import java.util.UUID;

public interface RatingRepository {
    void save(Rating rating);
    List<Rating> findByProductId(UUID productId);
}
