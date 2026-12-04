package ir.ac.store.presentation.cli;

import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/** Line-oriented, injectable I/O. EOF always returns control to the application's exit. */
public final class ConsoleInput {
    public static final class EndOfInput extends RuntimeException { }

    private final BufferedReader reader;
    private final PrintWriter writer;
    private final Console console;

    public ConsoleInput(Reader reader, Writer writer) {
        this(reader, writer, null);
    }

    public ConsoleInput(Reader reader, Writer writer, Console console) {
        this.reader = new BufferedReader(reader);
        this.writer = new PrintWriter(writer, true);
        this.console = console;
    }

    public void println(String text) { writer.println(text); }

    public String line(String prompt) {
        writer.print(prompt + ": "); writer.flush();
        try {
            String value = reader.readLine();
            if (value == null) { throw new EndOfInput(); }
            return value;
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    public String password(String prompt) {
        if (console == null) { return line(prompt); }
        char[] characters = console.readPassword("%s: ", prompt);
        if (characters == null) { throw new EndOfInput(); }
        try { return new String(characters); }
        finally { Arrays.fill(characters, '\0'); }
    }

    public int integer(String prompt) {
        try { return Integer.parseInt(digits(line(prompt)).strip()); }
        catch (NumberFormatException ex) {
            throw new ShopException(ShopException.Code.INVALID_INPUT, "Enter a valid integer.");
        }
    }

    public Money money(String prompt) { return Money.of(digits(line(prompt))); }

    public boolean yes(String prompt) {
        String result = line(prompt + " (y/yes or n/no)").strip();
        if (result.equalsIgnoreCase("y") || result.equalsIgnoreCase("yes") || result.equals("بله")) { return true; }
        if (result.equalsIgnoreCase("n") || result.equalsIgnoreCase("no") || result.equals("خیر")) { return false; }
        throw new ShopException(ShopException.Code.INVALID_INPUT, "Answer must be yes or no.");
    }

    public <T> T choose(List<T> options, Function<T, String> label) {
        if (options.isEmpty()) { throw new ShopException(ShopException.Code.NOT_FOUND, "No options are available."); }
        for (int i = 0; i < options.size(); i++) { println((i + 1) + ") " + label.apply(options.get(i))); }
        int selected = integer("Option number");
        Rules.check(selected >= 1 && selected <= options.size(), "Option number is invalid.");
        return options.get(selected - 1);
    }

    public String digits(String value) {
        StringBuilder result = new StringBuilder();
        for (char character : value.toCharArray()) {
            int digit = Character.digit(character, 10);
            result.append(digit < 0 ? character : (char) ('0' + digit));
        }
        return result.toString();
    }
}
