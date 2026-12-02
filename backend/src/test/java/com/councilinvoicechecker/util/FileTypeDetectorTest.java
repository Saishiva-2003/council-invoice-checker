package com.councilinvoicechecker.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class FileTypeDetectorTest {

    @Test
    void detectsPdf() {
        byte[] pdf = "%PDF-1.7\n...".getBytes(StandardCharsets.US_ASCII);
        assertThat(FileTypeDetector.detect(pdf)).contains(FileTypeDetector.PDF);
    }

    @Test
    void detectsPng() {
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        assertThat(FileTypeDetector.detect(png)).contains(FileTypeDetector.PNG);
    }

    @Test
    void detectsJpeg() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00};
        assertThat(FileTypeDetector.detect(jpeg)).contains(FileTypeDetector.JPEG);
    }

    @Test
    void rejectsUnknownOrTinyFiles() {
        assertThat(FileTypeDetector.detect("hello world".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(FileTypeDetector.detect(new byte[]{1, 2})).isEmpty();
        assertThat(FileTypeDetector.detect(null)).isEmpty();
    }
}