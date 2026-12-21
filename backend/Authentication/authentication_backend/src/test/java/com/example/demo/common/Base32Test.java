package com.example.demo.common;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Test vector lay tu RFC 4648, muc 10.
 */
class Base32Test {

    @Test
    void encodeMatchesRfc4648Vectors() {

        assertEquals("MY", encode("f"));
        assertEquals("MZXQ", encode("fo"));
        assertEquals("MZXW6", encode("foo"));
        assertEquals("MZXW6YQ", encode("foob"));
        assertEquals("MZXW6YTB", encode("fooba"));
        assertEquals("MZXW6YTBOI", encode("foobar"));
    }

    @Test
    void decodeMatchesRfc4648Vectors() {

        assertEquals("f", decode("MY"));
        assertEquals("fo", decode("MZXQ"));
        assertEquals("foo", decode("MZXW6"));
        assertEquals("foobar", decode("MZXW6YTBOI"));
    }

    @Test
    void decodeIsCaseInsensitiveAndIgnoresPadding() {

        assertEquals("foo", decode("mzxw6"));
        assertEquals("foo", decode("MZXW6==="));
        assertEquals("foo", decode("mzxw 6"));
    }

    @Test
    void roundTripRandomBytes() {

        byte[] original = new byte[20];

        for (int i = 0; i < original.length; i++) {
            original[i] = (byte) (i * 7 + 13);
        }

        assertArrayEquals(original, Base32.decode(Base32.encode(original)));
    }

    @Test
    void emptyInputIsSafe() {
        assertEquals("", Base32.encode(new byte[0]));
        assertEquals(0, Base32.decode("").length);
    }

    @Test
    void rejectsInvalidCharacters() {
        assertThrows(
                IllegalArgumentException.class,
                () -> Base32.decode("MZXW1")
        );
    }

    private String encode(String value) {
        return Base32.encode(value.getBytes(StandardCharsets.US_ASCII));
    }

    private String decode(String value) {
        return new String(
                Base32.decode(value),
                StandardCharsets.US_ASCII
        );
    }
}