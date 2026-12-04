package ir.ac.store.modules.payment.api;


/** Demo-only control used by the CLI; the gateway implementation remains replaceable. */
public interface PaymentSimulator {
    enum Outcome { SUCCESS, FAILURE, WRONG_AMOUNT, UNVERIFIED }

    void nextOutcome(Outcome outcome);
}
