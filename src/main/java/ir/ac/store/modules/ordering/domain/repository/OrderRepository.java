package ir.ac.store.modules.ordering.domain.repository;

import ir.ac.store.modules.ordering.domain.entity.Order;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for Order; no persistence technology crosses this boundary. */
public interface OrderRepository {
    Optional<Order> findById(UUID id);
    List<Order> findAll();
    void save(Order value);
}
