package ir.ac.store.workflows.api;

import java.util.List;
import java.util.UUID;

public interface ProductBrowsingApi {
    List<ProductView> search(ProductQuery query);
    ProductDetails details(UUID id);
}
