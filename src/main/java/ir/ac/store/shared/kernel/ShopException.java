package ir.ac.store.shared.kernel;


/** An expected failure. Its code is stable; its message is suitable for the CLI. */
public final class ShopException extends RuntimeException {
    public enum Code { INVALID_INPUT, DUPLICATE, UNAUTHENTICATED, FORBIDDEN, NOT_FOUND,
        OUT_OF_STOCK, EMPTY_CART, NOT_PAYABLE, PAYMENT_REJECTED }

    private final Code code;

    public ShopException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public Code code() { return code; }
}
