package com.rubiks.solver.web;

import com.rubiks.solver.cube.CubeValidator;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates the submitted cube state: length, colour letters, nine of each colour, and
 * finally that the cube can physically exist (so the solver is never handed an impossible cube).
 */
public final class CubeInputForm {

    public static final String PLACEHOLDER = "WWWWWWWWWRRRRRRRRRGGGGGGGGGOOOOOOOOOBBBBBBBBBYYYYYYYYY";
    public static final String HELP_TEXT = "Enter 54 characters representing your cube. "
            + "Use W=White, Y=Yellow, R=Red, O=Orange, B=Blue, G=Green. "
            + "Order: Top(9) Front(9) Right(9) Back(9) Left(9) Bottom(9)";
    private static final String VALID_COLORS = "WYROBG";

    /** What the user typed, shown back in the input. */
    private final String rawValue;
    private final List<String> errors = new ArrayList<>();
    private String cleanedValue;

    private CubeInputForm(String rawValue) {
        this.rawValue = rawValue;
    }

    public static CubeInputForm empty() {
        return new CubeInputForm(null);
    }

    public static CubeInputForm bind(String submitted) {
        CubeInputForm form = new CubeInputForm(submitted);
        form.validate();
        return form;
    }

    private void validate() {
        String data = rawValue == null ? "" : rawValue.strip();
        if (data.isEmpty()) {
            errors.add("Please enter your cube state.");
            return;
        }
        if (data.length() < 54) {
            errors.add("Cube state must be exactly 54 characters. You entered too few.");
            return;
        }
        if (data.length() > 54) {
            errors.add("Cube state must be exactly 54 characters. You entered too many.");
            return;
        }
        data = data.toUpperCase();

        // Check 1: only valid colour characters
        StringBuilder invalid = new StringBuilder();
        data.chars().filter(c -> VALID_COLORS.indexOf(c) < 0).distinct().sorted().forEach(c -> {
            if (!invalid.isEmpty()) invalid.append(", ");
            invalid.append((char) c);
        });
        if (!invalid.isEmpty()) {
            errors.add("Invalid characters found: " + invalid + ". Only use W, Y, R, O, B, G.");
            return;
        }

        // Check 2: each colour exactly 9 times
        List<String> wrongCounts = new ArrayList<>();
        for (char color : VALID_COLORS.toCharArray()) {
            long count = data.chars().filter(c -> c == color).count();
            if (count != 9) wrongCounts.add(color + "=" + count);
        }
        if (!wrongCounts.isEmpty()) {
            errors.add("Each color must appear exactly 9 times. Wrong counts: " + String.join(", ", wrongCounts));
            return;
        }

        // Check 3: the cube must be physically possible
        String problem = CubeValidator.findProblem(data);
        if (problem != null) {
            errors.add(problem);
            return;
        }
        cleanedValue = data;
    }

    public boolean isValid() {
        return rawValue != null && errors.isEmpty();
    }

    public String getValue() {
        return rawValue == null ? "" : rawValue;
    }

    public String getCleanedValue() {
        return cleanedValue;
    }

    public List<String> getErrors() {
        return errors;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public String getPlaceholder() {
        return PLACEHOLDER;
    }

    public String getHelpText() {
        return HELP_TEXT;
    }
}
