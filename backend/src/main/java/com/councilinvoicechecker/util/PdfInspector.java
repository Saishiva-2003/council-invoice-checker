package com.councilinvoicechecker.util;

import com.councilinvoicechecker.exception.InvalidFileException;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class PdfInspector {

    // Fewer real characters than this = treat as a scanned (image-only) PDF
    private static final int MIN_TEXT_CHARS = 30;

    public PdfInfo inspect(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            int pageCount = document.getNumberOfPages();

            String text = new PDFTextStripper().getText(document);
            text = (text == null) ? "" : text.strip();

            int visibleChars = text.replaceAll("\\s+", "").length();
            boolean hasTextLayer = visibleChars >= MIN_TEXT_CHARS;

            log.debug("PDF inspected: {} pages, text layer = {}", pageCount, hasTextLayer);
            return new PdfInfo(pageCount, hasTextLayer, text);

        } catch (InvalidPasswordException e) {
            throw new InvalidFileException(
                    "This PDF is password-protected. Please ask the supplier for an unlocked copy.", e);
        } catch (IOException e) {
            throw new InvalidFileException(
                    "This file could not be opened as a PDF. It may be damaged.", e);
        }
    }
}