package com.councilinvoicechecker.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class HashUtil {

    private HashUtil() {
        // utility class, no instances
    }

    /**
     * Returns the SHA-256 hash of the data as 64 lowercase hex characters.
     * The same file always gives the same hash, so we can detect re-uploads.
     */
    public static String sha256Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(data));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed in every Java runtime, so this should never happen
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}