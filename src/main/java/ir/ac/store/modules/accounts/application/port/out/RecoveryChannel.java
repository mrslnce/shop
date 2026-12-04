package ir.ac.store.modules.accounts.application.port.out;


/** External delivery boundary. The application uses a clearly labelled local demo. */
public interface RecoveryChannel {
    void deliver(String identity, String code);
}
