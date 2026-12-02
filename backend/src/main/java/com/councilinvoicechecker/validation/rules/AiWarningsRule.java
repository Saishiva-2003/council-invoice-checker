package com.councilinvoicechecker.validation.rules;

import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.councilinvoicechecker.validation.Issues.warning;

@Component
public class AiWarningsRule implements ValidationRule {

    private static final int MAX_WARNINGS = 10;

    @Override
    public List<ValidationIssue> validate(ValidationContext context) {
        return context.aiWarnings().stream()
                .filter(w -> w != null && !w.isBlank())
                .limit(MAX_WARNINGS)
                .map(w -> warning("AI_UNCERTAIN", null, "AI was unsure: " + w.trim()))
                .toList();
    }
}