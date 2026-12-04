package ir.ac.store.modules.cart.application.usecase;

import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.cart.api.CartApi;
import ir.ac.store.modules.cart.api.CartLineSnapshot;
import ir.ac.store.modules.cart.api.CartSnapshot;
import ir.ac.store.modules.cart.api.CartView;
import ir.ac.store.modules.cart.api.PricedLine;
import ir.ac.store.modules.cart.application.port.out.AccessControlPort;
import ir.ac.store.modules.cart.application.port.out.ProductLookupPort;
import ir.ac.store.modules.cart.application.port.out.StockLookupPort;
import ir.ac.store.modules.cart.domain.entity.Cart;
import ir.ac.store.modules.cart.domain.repository.CartRepository;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.util.List;
import java.util.UUID;

public final class CartService implements CartApi {
    private final CartRepository carts;
    private final AccessControlPort access;
    private final ProductLookupPort products;
    private final StockLookupPort stocks;
    public CartService(CartRepository carts, AccessControlPort access, ProductLookupPort products, StockLookupPort stocks) {
        this.carts = carts; this.access = access; this.products = products; this.stocks = stocks;
    }
    @Override public CartView add(Session session, UUID productId, Quantity quantity) {
        Cart cart = cart(session); Rules.required(quantity, "Quantity");
        long total = (long) cart.quantityOf(productId) + quantity.value();
        Rules.check(total <= Integer.MAX_VALUE, "Quantity exceeds the supported limit.");
        Quantity next = new Quantity((int) total); requireAvailable(productId, next);
        cart.setQuantity(productId, next); carts.save(cart); return view(session);
    }
    @Override public CartView changeQuantity(Session session, UUID productId, Quantity quantity) {
        Cart cart = cart(session);
        if (cart.quantityOf(productId) == 0) { throw new ShopException(ShopException.Code.NOT_FOUND, "Product is not in your cart."); }
        requireAvailable(productId, Rules.required(quantity, "Quantity"));
        cart.setQuantity(productId, quantity); carts.save(cart); return view(session);
    }
    @Override public void remove(Session session, UUID productId) { Cart cart = cart(session); cart.remove(productId); carts.save(cart); }
    @Override public void clear(Session session) { Cart cart = cart(session); cart.clear(); carts.save(cart); }
    @Override public CartSnapshot snapshot(Session session) {
        Cart cart = cart(session);
        return new CartSnapshot(cart.ownerId(), cart.lines().stream().map(l -> new CartLineSnapshot(l.productId(), l.quantity())).toList());
    }
    @Override public CartView view(Session session) {
        List<PricedLine> lines = cart(session).lines().stream().map(line -> {
            var product = products.detail(line.productId());
            return new PricedLine(product.id(), product.data().name(), product.data().price(), line.quantity(),
                    stocks.stock(product.id()).quantity(), product.active());
        }).toList();
        Money total = lines.stream().map(PricedLine::total).reduce(Money.ZERO, Money::add);
        return new CartView(lines, total, lines.stream().mapToLong(l -> l.quantity().value()).sum());
    }
    private Cart cart(Session session) {
        UUID owner = access.authenticate(session, Role.CUSTOMER).id();
        return carts.findById(owner).orElseGet(() -> new Cart(owner));
    }
    private void requireAvailable(UUID id, Quantity quantity) {
        if (!products.detail(id).active()) { throw new ShopException(ShopException.Code.NOT_PAYABLE, "Inactive products cannot be purchased."); }
        if (stocks.stock(id).quantity() < quantity.value()) { throw new ShopException(ShopException.Code.OUT_OF_STOCK, "Insufficient stock."); }
    }
}
