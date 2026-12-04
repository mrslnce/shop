import bootstrap.Shop;
import java.time.*;
import java.util.*;
import modules.accounts.api.*;
import modules.catalog.api.*;
import modules.payment.infrastructure.gateway.FakePaymentGateway;
import shared.kernel.*;

public class Phase2Snapshot {
  public static void main(String[] args) {
    var shop = new Shop(Clock.fixed(Instant.parse("2026-12-04T10:00:00Z"), ZoneOffset.UTC), new FakePaymentGateway(), (id, code) -> {}, 1000);
    shop.auth.bootstrapAdmin("admin@example.com", "admin-pass");
    var admin=shop.auth.login("admin@example.com", "admin-pass");
    shop.auth.register("alice@example.com", "alice-pass");
    var alice=shop.auth.login("alice@example.com", "alice-pass");
    shop.users.editProfile(alice,"Alice","alice@example.com");
    var address=shop.users.addAddress(alice,new AddressData("Alice","09111111111","Iran","Tehran","University St","1234567890","House",true));
    var category=shop.catalog.addCategory(admin,"Computers",true);
    var product=shop.products.create(admin,new ProductData("Laptop","Description",Money.of("100.50"),"Brand",category.id(),List.of()),5);
    shop.carts.add(alice,product.id(),new Quantity(2));
    var order=shop.checkout.checkout(alice,address.id());
    var payment=shop.payments.pay(alice,order.id());
    var movement=shop.inventory.history(admin).getFirst();
    if(shop.products.detail(product.id()).stock()!=3 || !payment.amount().equals(Money.of("201"))) throw new AssertionError();
    System.out.println("{\"customerId\":\""+shop.auth.current(alice).id()+"\",\"productId\":\""+product.id()+"\",\"orderId\":\""+order.id()+"\",\"attemptId\":\""+payment.id()+"\",\"movementId\":\""+movement.id()+"\",\"addressId\":\""+address.id()+"\",\"initialStock\":5,\"stock\":3,\"quantity\":2,\"unitPrice\":100.5,\"total\":201}");
  }
}
