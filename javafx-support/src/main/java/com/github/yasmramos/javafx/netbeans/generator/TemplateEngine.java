package com.github.yasmramos.javafx.netbeans.generator;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

/**
 * Tiny template engine used for the bundled project templates.
 *
 * <p>Supported syntax:</p>
 * <ul>
 *   <li>{@code {{key}}} inserts the model value (missing values render as empty).</li>
 *   <li>{@code {{#key}}...{{/key}}} renders the body when the value is truthy.</li>
 *   <li>{@code {{^key}}...{{/key}}} renders the body when the value is falsy.</li>
 * </ul>
 * Blocks may be nested and may use different keys.
 */
public final class TemplateEngine {

    public String render(String template, Map<String, ?> model) {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(model, "model");
        return render(template, model, 0, template.length());
    }

    private String render(String template, Map<String, ?> model, int from, int to) {
        StringBuilder out = new StringBuilder(Math.max(16, to - from));
        int cursor = from;
        while (cursor < to) {
            int open = template.indexOf("{{", cursor);
            if (open < 0 || open >= to) {
                out.append(template, cursor, to);
                break;
            }
            out.append(template, cursor, open);

            int close = template.indexOf("}}", open + 2);
            if (close < 0 || close >= to) {
                out.append(template, open, to);
                break;
            }

            String token = template.substring(open + 2, close).trim();
            cursor = close + 2;
            if (token.isEmpty()) {
                continue;
            }

            char first = token.charAt(0);
            if (first == '#' || first == '^') {
                String key = token.substring(1).trim();
                int bodyEnd = findMatchingEnd(template, cursor, key, to);
                if (bodyEnd < 0) {
                    throw new IllegalArgumentException("Unclosed template block: " + token);
                }
                boolean positive = first == '#';
                if (isTruthy(model.get(key)) == positive) {
                    out.append(render(template, model, cursor, bodyEnd));
                }
                cursor = endTagEnd(template, bodyEnd, to);
            } else if (first == '/') {
                // Stray closing tag: leave it untouched rather than failing.
                out.append(template, open, cursor);
            } else {
                Object value = model.get(token);
                if (value != null) {
                    out.append(value);
                }
            }
        }
        return out.toString();
    }

    private int findMatchingEnd(String template, int from, String key, int to) {
        int depth = 1;
        int cursor = from;
        while (cursor < to) {
            int open = template.indexOf("{{", cursor);
            if (open < 0 || open >= to) {
                return -1;
            }
            int close = template.indexOf("}}", open + 2);
            if (close < 0 || close >= to) {
                return -1;
            }
            String token = template.substring(open + 2, close).trim();
            if ((token.startsWith("#") || token.startsWith("^"))
                    && token.substring(1).trim().equals(key)) {
                depth++;
            } else if (token.startsWith("/") && token.substring(1).trim().equals(key)) {
                depth--;
                if (depth == 0) {
                    return open;
                }
            }
            cursor = close + 2;
        }
        return -1;
    }

    private int endTagEnd(String template, int endTagStart, int to) {
        int close = template.indexOf("}}", endTagStart + 2);
        return close < 0 || close >= to ? to : close + 2;
    }

    private static boolean isTruthy(Object value) {
        if (value == null || Boolean.FALSE.equals(value)) {
            return false;
        }
        if (value instanceof CharSequence text) {
            return !text.isEmpty();
        }
        if (value instanceof Collection<?> collection) {
            return !collection.isEmpty();
        }
        if (value instanceof Map<?, ?> map) {
            return !map.isEmpty();
        }
        return true;
    }
}
