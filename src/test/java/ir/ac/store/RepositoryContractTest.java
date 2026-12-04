package ir.ac.store;

import ir.ac.store.modules.cart.domain.entity.Cart;
import ir.ac.store.modules.cart.infrastructure.persistence.memory.InMemoryCartRepository;
import ir.ac.store.modules.catalog.domain.entity.Product;
import ir.ac.store.modules.catalog.domain.valueobject.ProductData;
import ir.ac.store.modules.catalog.infrastructure.persistence.memory.InMemoryProductRepository;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RepositoryContractTest {
    @Test void repositoryReadsAndWritesDetachMutableAggregates() {
        var repository = new InMemoryCartRepository();
        UUID owner = UUID.randomUUID();
        UUID product = UUID.randomUUID();
        Cart cart = new Cart(owner);
        cart.setQuantity(product, new Quantity(2));
        repository.save(cart);
        cart.clear();
        assertEquals(2, repository.findById(owner).orElseThrow().quantityOf(product));
        Cart retrieved = repository.findById(owner).orElseThrow();
        retrieved.clear();
        assertEquals(2, repository.findById(owner).orElseThrow().quantityOf(product));
        repository.save(retrieved);
        assertTrue(repository.findById(owner).orElseThrow().lines().isEmpty());
    }

    @Test void checkpointRestoresUpdatesAndRemovesNewAggregates() {
        var repository = new InMemoryProductRepository();
        var data = new ProductData("Book", "", Money.of("10"), "", UUID.randomUUID(), List.of());
        Product original = new Product(UUID.randomUUID(), data, Instant.EPOCH);
        repository.save(original);
        Object checkpoint = repository.checkpoint();
        original.deactivate();
        repository.save(original);
        Product added = new Product(UUID.randomUUID(), data, Instant.EPOCH);
        repository.save(added);
        repository.restore(checkpoint);
        assertTrue(repository.findById(original.id()).orElseThrow().active());
        assertTrue(repository.findById(added.id()).isEmpty());
    }
}
