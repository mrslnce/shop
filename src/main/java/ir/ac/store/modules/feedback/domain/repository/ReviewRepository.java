package ir.ac.store.modules.feedback.domain.repository;

import ir.ac.store.modules.feedback.domain.entity.Review;
import java.util.List;

/** Storage contract for Review; no persistence technology crosses this boundary. */
public interface ReviewRepository {
    List<Review> findAll();
    void save(Review value);
}
