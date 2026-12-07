package com.github.yasmramos.javafx.netbeans.generator;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Small helpers for validating Java package and class names.
 */
public final class JavaNames {

    private static final Pattern IDENTIFIER =
            Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");

    private static final Set<String> KEYWORDS = Set.of(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
            "class", "const", "continue", "default", "do", "double", "else", "enum",
            "extends", "final", "finally", "float", "for", "goto", "if", "implements",
            "import", "instanceof", "int", "interface", "long", "native", "new",
            "package", "private", "protected", "public", "return", "short", "static",
            "strictfp", "super", "switch", "synchronized", "this", "throw", "throws",
            "transient", "try", "void", "volatile", "while", "_", "var", "yield");

    private JavaNames() {
    }

    public static boolean isJavaKeyword(String value) {
        return value != null && KEYWORDS.contains(value);
    }

    public static boolean isValidIdentifier(String value) {
        return value != null && IDENTIFIER.matcher(value).matches() && !isJavaKeyword(value);
    }

    public static boolean isValidPackage(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (String segment : value.split("\\.", -1)) {
            if (!isValidIdentifier(segment)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isValidClassName(String value) {
        return isValidIdentifier(value);
    }
}
