package ir.ac.store;


/** Stable executable entry point; composition lives in bootstrap. */
public final class Main {
    private Main() { }
    public static void main(String[] args) { ir.ac.store.bootstrap.Main.main(args); }
}
