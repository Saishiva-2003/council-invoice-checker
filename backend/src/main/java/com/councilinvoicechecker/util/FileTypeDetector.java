package com.councilinvoicechecker.util;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Detects the real file type from the file's first bytes ("magic numbers"),
 * instead of trusting the file name or the Content-Type sent by the browser.
 */
public final class FileTypeDetector {

    public static final String PDF = "application/pdf";
    public static final String PNG = "image/png";
    public static final String JPEG = "image/jpeg";

    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    // The PDF spec allows a few junk bytes before "%PDF-", so we search the first 1 KB
    private static final int PDF_HEADER_SEARCH_LIMIT = 1024;

    private FileTypeDetector() {
    }

    public static Optional<String> detect(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return Optional.empty();
        }
        if (startsWith(bytes, PNG_SIGNATURE)) {
            return Optional.of(PNG);
        }
        if (startsWith(bytes, JPEG_SIGNATURE)) {
            return Optional.of(JPEG);
        }
        if (containsNearStart(bytes, PDF_SIGNATURE, PDF_HEADER_SEARCH_LIMIT)) {
            return Optional.of(PDF);
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean containsNearStart(byte[] data, byte[] pattern, int limit) {
        int max = Math.min(data.length, limit) - pattern.length;
        for (int start = 0; start <= max; start++) {
            boolean match = true;
            for (int j = 0; j < pattern.length; j++) {
                if (data[start + j] != pattern[j]) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return true;
            }
        }
        return false;
    }
}