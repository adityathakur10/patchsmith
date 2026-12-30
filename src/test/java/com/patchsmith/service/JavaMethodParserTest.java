package com.patchsmith.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.patchsmith.dto.CodeMethod;
import java.util.List;
import org.junit.jupiter.api.Test;

class JavaMethodParserTest {

    private final JavaMethodParser parser = new JavaMethodParser();

    @Test
    void findsEveryMethodWithItsClassAndLines() {
        String source = """
                public class Cart {
                    private int quantity;

                    // price of everything in the cart
                    public int total() {
                        return 10 * quantity;
                    }

                    static class Item {
                        Item() {
                        }
                    }
                }
                """;

        List<CodeMethod> methods = parser.parse(source).orElseThrow();

        assertEquals(2, methods.size());
        CodeMethod total = methods.get(0);
        assertEquals("Cart", total.className());
        assertEquals("total", total.methodName());
        assertEquals(5, total.startLine());
        assertEquals(7, total.endLine());
        assertTrue(total.text().startsWith("    // price of everything"), total.text());
        assertEquals("Item", methods.get(1).className());
    }

    @Test
    void returnsNothingForBrokenCode() {
        assertTrue(parser.parse("public class {").isEmpty());
    }
}
