package com.github.yasmramos.javafx.netbeans.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

class TemplateEngineTest {

    private final TemplateEngine engine = new TemplateEngine();

    @Test
    void replacesVariablesAndLeavesUnknownOnesEmpty() {
        String rendered = engine.render("Hello {{name}}{{missing}}!", Map.of("name", "World"));
        assertEquals("Hello World!", rendered);
    }

    @Test
    void rendersPositiveBlockOnlyWhenTruthy() {
        String template = "a{{#flag}}X{{/flag}}b";
        assertEquals("aXb", engine.render(template, Map.of("flag", true)));
        assertEquals("ab", engine.render(template, Map.of("flag", false)));
        assertEquals("ab", engine.render(template, Map.of()));
    }

    @Test
    void rendersInvertedBlockOnlyWhenFalsy() {
        String template = "a{{^flag}}X{{/flag}}b";
        assertEquals("aXb", engine.render(template, Map.of("flag", false)));
        assertEquals("ab", engine.render(template, Map.of("flag", true)));
    }

    @Test
    void supportsNestedBlocksWithDifferentKeys() {
        String template = "{{#outer}}A{{#inner}}B{{/inner}}C{{/outer}}";
        assertEquals("ABC", engine.render(template, Map.of("outer", true, "inner", true)));
        assertEquals("AC", engine.render(template, Map.of("outer", true, "inner", false)));
        assertEquals("", engine.render(template, Map.of("outer", false, "inner", true)));
    }

    @Test
    void supportsNestedBlocksWithTheSameKey() {
        String template = "{{#a}}1{{#a}}2{{/a}}3{{/a}}";
        assertEquals("123", engine.render(template, Map.of("a", true)));
    }

    @Test
    void failsOnUnclosedBlock() {
        assertThrows(IllegalArgumentException.class,
                () -> engine.render("{{#flag}}oops", Map.of("flag", true)));
    }
}
