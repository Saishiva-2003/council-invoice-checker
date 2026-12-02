package com.councilinvoicechecker.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VendorNameNormalizerTest {

    @Test
    void removesSuffixesPunctuationAndCase() {
        assertThat(VendorNameNormalizer.normalize("ACME Ltd.")).isEqualTo("acme");
        assertThat(VendorNameNormalizer.normalize("Acme Limited")).isEqualTo("acme");
        assertThat(VendorNameNormalizer.normalize("  acme   LTD  ")).isEqualTo("acme");
    }

    @Test
    void handlesAccentsAndAmpersand() {
        assertThat(VendorNameNormalizer.normalize("Müller & Sons GmbH")).isEqualTo("muller and sons");
    }

    @Test
    void removesMultipleSuffixes() {
        assertThat(VendorNameNormalizer.normalize("Infotech Pvt Ltd")).isEqualTo("infotech");
    }

    @Test
    void keepsNameIfItIsOnlyASuffixWord() {
        assertThat(VendorNameNormalizer.normalize("Limited")).isEqualTo("limited");
    }

    @Test
    void returnsNullForBlank() {
        assertThat(VendorNameNormalizer.normalize(null)).isNull();
        assertThat(VendorNameNormalizer.normalize("   ")).isNull();
        assertThat(VendorNameNormalizer.normalize("...")).isNull();
    }
}