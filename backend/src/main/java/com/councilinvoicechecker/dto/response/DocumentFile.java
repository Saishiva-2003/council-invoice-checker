package com.councilinvoicechecker.dto.response;

/**
 * The original uploaded file, so the clerk can view it next to the extracted data.
 */
public record DocumentFile(String filename, String contentType, byte[] content) {
}