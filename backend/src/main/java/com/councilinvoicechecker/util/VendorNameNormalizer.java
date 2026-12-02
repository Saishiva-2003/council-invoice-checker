package com.councilinvoicechecker.util;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Turns vendor names into a comparable form for duplicate detection:
 * "ACME Ltd."  -> "acme"
 * "Acme Limited" -> "acme"
 * "Müller & Sons GmbH" -> "muller and sons"
 */
public final class VendorNameNormalizer {

    private static final Set<String> COMPANY_SUFFIXES = Set.of(
            "ltd", "limited", "plc", "llp", "llc", "inc", "incorporated",
            "co", "company", "corp", "corporation", "gmbh", "pvt", "private");

    private VendorNameNormalizer() {
    }

    public static String normalize(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }

        String cleaned = Normalizer.normalize(name, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "")          // remove accents: ü -> u
                .toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replaceAll("[^a-z0-9 ]", " ")     // remove punctuation
                .trim();

        if (cleaned.isEmpty()) {
            return null;
        }

        List<String> words = new ArrayList<>(Arrays.asList(cleaned.split("\\s+")));

        // Remove company suffixes from the end ("pvt ltd", "limited"), but never remove the last word
        while (words.size() > 1 && COMPANY_SUFFIXES.contains(words.get(words.size() - 1))) {
            words.remove(words.size() - 1);
        }

        return String.join(" ", words);
    }
}