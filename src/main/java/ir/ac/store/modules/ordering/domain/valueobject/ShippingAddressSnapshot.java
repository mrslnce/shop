package ir.ac.store.modules.ordering.domain.valueobject;

import ir.ac.store.shared.kernel.Rules;

/** Immutable shipping details. Postal codes are not restricted to one country. */
public record ShippingAddressSnapshot(String recipient, String phone, String country, String city,
                          String street, String postalCode, String label, boolean defaultAddress) {
    public ShippingAddressSnapshot {
        recipient = Rules.text(recipient, "Recipient");
        phone = Rules.text(phone, "Phone number");
        Rules.check(phone.matches("\\+?[0-9]{8,15}"), "Phone number format is invalid.");
        country = Rules.text(country, "Country");
        city = Rules.text(city, "City");
        street = Rules.text(street, "Street address");
        postalCode = Rules.text(postalCode, "Postal code");
        Rules.check(postalCode.matches("[\\p{L}\\p{N} -]{3,20}"), "Postal code format is invalid.");
        label = Rules.text(label, "Address label");
    }

    public ShippingAddressSnapshot withDefault(boolean selected) {
        return new ShippingAddressSnapshot(recipient, phone, country, city, street, postalCode, label, selected);
    }
}
