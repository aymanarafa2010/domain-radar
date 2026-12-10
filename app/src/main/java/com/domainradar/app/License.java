package com.domainradar.app;

import java.security.MessageDigest;

/**
 * License key format and validation, with no Android dependencies so it can be unit tested.
 *
 * A key is DR-AAAA-BBBB-CCCC: two four-character groups chosen by whoever issues the key, and a
 * four-character checksum of those two groups. The groups accept A-Z and 0-9. The checksum is
 * Base32 (A-Z2-7), which is a subset of that alphabet, so any checksum character is legal in the
 * group positions too.
 *
 * Input is normalised before it is checked: lowercase is accepted, spaces and dashes are optional,
 * Arabic-Indic digits (٠-٩ and ۰-۹) are read as 0-9, and invisible bidi marks are dropped. So a key
 * typed on an Arabic keyboard, or pasted from a chat, still works.
 */
public final class License {

    /** Length of "DR" + three four-character groups. */
    public static final int LENGTH = 14;
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    public static final String EMPTY = "empty";
    public static final String LENGTH_WRONG = "length";
    public static final String PREFIX_WRONG = "prefix";
    public static final String BAD_CHARS = "chars";
    public static final String CHECKSUM_WRONG = "checksum";

    private License() {
    }

    /** Uppercases and keeps only A-Z and 0-9, reading Arabic-Indic digits as ASCII digits. */
    public static String normalize(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '\u0660' && c <= '\u0669') {
                c = (char) ('0' + (c - '\u0660'));
            } else if (c >= '\u06F0' && c <= '\u06F9') {
                c = (char) ('0' + (c - '\u06F0'));
            }
            if (c >= 'a' && c <= 'z') c = (char) (c - 32);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
            if (ok) sb.append(c);
        }
        return sb.toString();
    }

    /** Puts the dashes back into a normalised key, for display and storage. */
    public static String format(String normalized) {
        if (normalized == null || normalized.length() != LENGTH) return normalized == null ? "" : normalized;
        return normalized.substring(0, 2) + "-" + normalized.substring(2, 6) + "-"
                + normalized.substring(6, 10) + "-" + normalized.substring(10);
    }

    /** Why a key is rejected, or null when it is valid. */
    public static String reason(String raw) {
        String k = normalize(raw);
        if (k.isEmpty()) return EMPTY;
        if (k.length() != LENGTH) return LENGTH_WRONG;
        if (!k.startsWith("DR")) return PREFIX_WRONG;
        String body = k.substring(2, 10);
        String given = k.substring(10);
        if (!allowed(body) || !allowed(given)) return BAD_CHARS;
        if (!checksum(body).equals(given)) return CHECKSUM_WRONG;
        return null;
    }

    public static boolean valid(String raw) {
        return reason(raw) == null;
    }

    /** Builds a valid key for a group pair, used when issuing keys and in the tests. */
    public static String make(String body) {
        String b = normalize(body);
        if (b.length() != 8) throw new IllegalArgumentException("body must be 8 characters: " + b);
        return format("DR" + b + checksum(b));
    }

    private static boolean allowed(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
            if (!ok) return false;
        }
        return true;
    }

    /** First four Base32 characters of a SHA-256 over the key body. */
    public static String checksum(String body) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(("domainradar-v1:" + body).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            int bits = 0;
            int buffer = 0;
            for (byte b : h) {
                buffer = (buffer << 8) | (b & 0xFF);
                bits += 8;
                while (bits >= 5 && sb.length() < 4) {
                    sb.append(ALPHABET.charAt((buffer >> (bits - 5)) & 31));
                    bits -= 5;
                }
                if (sb.length() >= 4) break;
            }
            return sb.toString();
        } catch (Exception e) {
            return "AAAA";
        }
    }

    /** For logging: never write a whole key to the log. */
    public static String mask(String raw) {
        String k = normalize(raw);
        if (k.length() < 6) return "***";
        return k.substring(0, 2) + "***" + k.substring(k.length() - 2);
    }
}
