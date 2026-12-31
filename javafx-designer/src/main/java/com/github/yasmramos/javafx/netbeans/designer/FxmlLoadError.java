package com.github.yasmramos.javafx.netbeans.designer;

import javafx.fxml.LoadException;
import org.xml.sax.SAXParseException;

/**
 * Turns a Scene Builder / {@code FXMLLoader} failure into a message that names
 * the actual problem.
 *
 * <p>{@link LoadException} carries no message of its own, so reporting
 * {@code IOException#getMessage()} leaves the designer with an empty reason.</p>
 */
final class FxmlLoadError {

    private static final int MAX_LENGTH = 400;

    private FxmlLoadError() {
    }

    static String describe(Throwable throwable) {
        String deepest = null;
        for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
            if (cause instanceof SAXParseException && cause.getMessage() != null) {
                return shorten(cause.getMessage());
            }
            if (cause instanceof ClassNotFoundException) {
                return shorten("Class not found: " + cause.getMessage());
            }
            if (cause.getMessage() != null && !cause.getMessage().isBlank()) {
                deepest = cause.getMessage();
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return deepest == null ? throwable.getClass().getSimpleName() : shorten(deepest);
    }

    private static String shorten(String message) {
        String singleLine = message.replaceAll("\\s+", " ").trim();
        return singleLine.length() <= MAX_LENGTH
                ? singleLine
                : singleLine.substring(0, MAX_LENGTH) + "...";
    }
}
