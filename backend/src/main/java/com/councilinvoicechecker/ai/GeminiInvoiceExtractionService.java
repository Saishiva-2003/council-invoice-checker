package com.councilinvoicechecker.ai;

import com.councilinvoicechecker.dto.ai.ExtractedInvoice;
import com.councilinvoicechecker.dto.ai.ExtractionResult;
import com.councilinvoicechecker.exception.AiExtractionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.content.Media;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;

import java.util.Set;

@Slf4j
@Service
public class GeminiInvoiceExtractionService implements InvoiceExtractionService {

    private static final Set<String> SUPPORTED_TYPES =
            Set.of("application/pdf", "image/png", "image/jpeg");

    // Kept short on purpose: every extra instruction and every extra output field makes the AI slower.
    // Date-format ambiguity and "is this value really on the document" are checked in Java
    // (DateRule, EvidenceRule), so the AI is not asked to do them.
    private static final String SYSTEM_PROMPT = """
            You are a careful accounts-payable data extraction assistant for a UK city council.
            You read supplier invoices (PDFs, scans or photos) and return structured data.

            Rules:
            1. Only report what is printed on the document. NEVER guess or calculate a missing value; use null.
            2. The vendor is the SUPPLIER who is asking to be paid, not the council.
            3. Amounts: plain numbers only, no currency symbols or thousand separators (1234.50, not "£1,234.50").
               Credit notes use negative amounts.
            4. Dates: convert to yyyy-MM-dd AND also copy the date exactly as printed.
               This is a UK customer, so read numeric dates as day/month/year.
               Do not add warnings about date format; the application checks that itself.
            5. Include every line item from every page, in order.
            6. Leave the evidence list empty.
            7. Add a warning for anything uncertain: blurry or handwritten text, crossed-out values,
               totals that do not seem to match, multiple possible invoice numbers.
            8. If the document is not an invoice (receipt, statement, letter), set documentType accordingly.
            """;

    private final ChatClient chatClient;
    private final String modelName;

    public GeminiInvoiceExtractionService(
            ChatClient.Builder chatClientBuilder,
            @Value("${spring.ai.google.genai.chat.options.model:gemini}") String modelName) {
        this.chatClient = chatClientBuilder.defaultSystem(SYSTEM_PROMPT).build();
        this.modelName = modelName;
    }

    @Override
    public ExtractionResult extract(byte[] fileBytes, String contentType) {
        if (fileBytes == null || fileBytes.length == 0) {
            throw new AiExtractionException("The uploaded file is empty.");
        }
        if (contentType == null || !SUPPORTED_TYPES.contains(contentType)) {
            throw new AiExtractionException("Unsupported file type: " + contentType);
        }

        BeanOutputConverter<ExtractedInvoice> converter = new BeanOutputConverter<>(ExtractedInvoice.class);

        // Build the message ourselves (not .user("...")) so the JSON schema's { } braces
        // are not treated as template placeholders.
        UserMessage userMessage = UserMessage.builder()
                .text("Extract the data from the attached document.\n\n" + converter.getFormat())
                .media(new Media(MimeType.valueOf(contentType), new ByteArrayResource(fileBytes)))
                .build();

        String rawResponse;
        try {
            long start = System.currentTimeMillis();
            rawResponse = chatClient.prompt()
                    .messages(userMessage)
                    .call()
                    .content();
            log.info("Gemini extraction ({}) finished in {} ms", modelName, System.currentTimeMillis() - start);
        } catch (Exception ex) {
            log.error("Gemini call failed", ex);
            throw new AiExtractionException(friendlyMessage(ex), ex);
        }

        if (rawResponse == null || rawResponse.isBlank()) {
            throw new AiExtractionException("The AI service returned an empty response.");
        }

        try {
            ExtractedInvoice data = converter.convert(rawResponse);
            return new ExtractionResult(data, rawResponse, modelName);
        } catch (Exception ex) {
            log.warn("Could not parse AI response: {}", rawResponse);
            throw new AiExtractionException("The AI response could not be read as invoice data.", ex, rawResponse);
        }
    }

    /** Turns provider errors into a message a clerk can act on. */
    private static String friendlyMessage(Exception ex) {
        String all = allMessages(ex);
        if (all.contains("429") || all.contains("RESOURCE_EXHAUSTED")) {
            return "The AI service limit was reached (free tier allows only a few requests per minute). "
                    + "Wait a minute, then use 'Re-run AI'.";
        }
        if (all.contains("503") || all.contains("UNAVAILABLE")) {
            return "The AI service is busy right now. Please use 'Re-run AI' in a minute.";
        }
        if (all.contains("401") || all.contains("403") || all.contains("API key")) {
            return "The AI service rejected the API key. Please ask an administrator to check the configuration.";
        }
        if (all.contains("404") || all.contains("NOT_FOUND")) {
            return "The configured AI model was not found. Please ask an administrator to check the model name.";
        }
        return "The AI service could not process the file. Please try again.";
    }

    /** Joins the messages of the exception and all its causes (the real reason is usually in a cause). */
    private static String allMessages(Throwable t) {
        StringBuilder sb = new StringBuilder();
        while (t != null) {
            sb.append(t.getMessage()).append(' ');
            t = t.getCause();
        }
        return sb.toString();
    }
}