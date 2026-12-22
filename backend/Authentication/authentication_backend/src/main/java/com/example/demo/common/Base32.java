package com.example.demo.common;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.Locale;

/**
 * Base32 encoder/decoder theo RFC 4648 (bang chu cai A-Z, 2-7).
 *
 * Google Authenticator yeu cau secret o dang Base32 khong padding,
 * nen lop nay khong sinh ky tu '='.
 */
public final class Base32 {

    private static final char[] ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();

    private static final int[] LOOKUP = new int[128];

    static {
        Arrays.fill(LOOKUP, -1);
        for (int i = 0; i < ALPHABET.length; i++) {
            LOOKUP[ALPHABET[i]] = i;
        }
    }

    private Base32() {
    }

    public static String encode(byte[] data) {

        if (data == null || data.length == 0) {
            return "";
        }

        StringBuilder out = new StringBuilder((data.length * 8 + 4) / 5);

        int buffer = 0;
        int bitsLeft = 0;

        for (byte value : data) {

            buffer = (buffer << 8) | (value & 0xFF);
            bitsLeft += 8;

            while (bitsLeft >= 5) {
                out.append(ALPHABET[(buffer >> (bitsLeft - 5)) & 0x1F]);
                bitsLeft -= 5;
            }
        }

        if (bitsLeft > 0) {
            out.append(ALPHABET[(buffer << (5 - bitsLeft)) & 0x1F]);
        }

        return out.toString();
    }

    public static byte[] decode(String encoded) {

        if (encoded == null) {
            throw new IllegalArgumentException("Chuỗi Base32 không được để trống");
        }

        // Bo padding, khoang trang va chuan hoa chu hoa
        String normalized = encoded
                .replace("=", "")
                .replace(" ", "")
                .replace("-", "")
                .toUpperCase(Locale.ROOT);

        ByteArrayOutputStream out = new ByteArrayOutputStream(
                normalized.length() * 5 / 8
        );

        int buffer = 0;
        int bitsLeft = 0;

        for (int i = 0; i < normalized.length(); i++) {

            char c = normalized.charAt(i);

            int value = c < 128 ? LOOKUP[c] : -1;

            if (value < 0) {
                throw new IllegalArgumentException(
                        "Ký tự Base32 không hợp lệ: " + c
                );
            }

            buffer = (buffer << 5) | value;
            bitsLeft += 5;

            if (bitsLeft >= 8) {
                out.write((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }

        return out.toByteArray();
    }
}