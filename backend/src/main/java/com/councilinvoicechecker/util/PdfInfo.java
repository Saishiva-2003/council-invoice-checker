package com.councilinvoicechecker.util;

/**
 * Result of inspecting a PDF.
 *
 * @param pageCount    number of pages
 * @param hasTextLayer true if the PDF contains real text (digital PDF);
 *                     false if it is only images (a scan), so we cannot cross-check the AI against text
 * @param text         all text PDFBox could read (empty for scans)
 */
public record PdfInfo(int pageCount, boolean hasTextLayer, String text) {
}