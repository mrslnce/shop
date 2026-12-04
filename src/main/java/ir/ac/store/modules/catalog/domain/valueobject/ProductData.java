package ir.ac.store.modules.catalog.domain.valueobject;

import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Rules;
import java.util.List;
import java.util.UUID;

/** Stock has its own audited operation and is not part of metadata edits. */
public record ProductData(String name, String description, Money price, String brand,
                          UUID categoryId, List<String> images) {
    public ProductData {
        name = Rules.text(name, "Product name");
        description = Rules.required(description, "Description").strip();
        Rules.required(price, "Price");
        brand = Rules.required(brand, "Brand").strip();
        Rules.required(categoryId, "Category");
        Rules.required(images, "Images");
        Rules.check(images.stream().allMatch(s -> s != null && !s.isBlank()), "Image URL is invalid.");
        images = List.copyOf(images);
    }
}
