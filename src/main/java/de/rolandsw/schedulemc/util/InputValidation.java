package de.rolandsw.schedulemc.util;

import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Zentrale Input-Validierung für alle Benutzereingaben
 *
 * SICHERHEIT: Verhindert Injection-Angriffe, DoS durch überlange Strings,
 * und ungültige Daten die zu Server-Crashes führen könnten.
 */
public class InputValidation {

    // Konstanten
    public static final int MAX_NPC_NAME_LENGTH = 32;
    public static final int MAX_PLOT_NAME_LENGTH = 64;
    public static final int MAX_TERRITORY_NAME_LENGTH = 48;  // OPTIMIERT: Territory Name Limit
    public static final int MAX_SKIN_FILE_LENGTH = 128;
    public static final double MAX_AMOUNT = 1_000_000_000_000.0;  // Max money amount

    // Aliase für Rückwärtskompatibilität
    public static class ValidationResult extends Result {
        private ValidationResult(boolean valid, String error, String errorKey, Object[] errorArgs, String sanitizedValue) {
            super(valid, error, errorKey, errorArgs, sanitizedValue);
        }

        public static ValidationResult success() { return new ValidationResult(true, null, null, null, null); }
        public static ValidationResult success(String sanitizedValue) { return new ValidationResult(true, null, null, null, sanitizedValue); }
        public static ValidationResult failure(String error) { return new ValidationResult(false, error, null, null, null); }
        public static ValidationResult failure(String errorKey, Object... args) { return new ValidationResult(false, null, errorKey, args, null); }

        // Konvertiert Result zu ValidationResult
        public static ValidationResult from(Result result) {
            return new ValidationResult(result.isValid(), result.getError(), result.getErrorKey(), result.getErrorArgs(), result.getSanitizedValue());
        }
    }

    // Weltgrenzen
    public static final int MIN_Y = -64;
    public static final int MAX_Y = 320;
    public static final int MAX_COORDINATE = 30_000_000;

    private static final Pattern ALLOWED_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_ äöüÄÖÜßéèêëàâáãåçñ\\-\\.]+$");
    private static final Pattern ALLOWED_FILENAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_\\-\\.]+$");

    public static class Result {
        private final boolean valid;
        private final String error;
        private final String errorKey;
        private final Object[] errorArgs;
        private final String sanitizedValue;

        protected Result(boolean valid, @Nullable String error, @Nullable String errorKey, @Nullable Object[] errorArgs, @Nullable String sanitizedValue) {
            this.valid = valid;
            this.error = error;
            this.errorKey = errorKey;
            this.errorArgs = errorArgs != null ? errorArgs.clone() : null;  // NOPMD
            this.sanitizedValue = sanitizedValue;
        }

        public static Result success() { return new Result(true, null, null, null, null); }
        public static Result success(String sanitizedValue) { return new Result(true, null, null, null, sanitizedValue); }
        public static Result failure(String error) { return new Result(false, error, null, null, null); }
        public static Result failure(String errorKey, Object... args) { return new Result(false, null, errorKey, args, null); }

        public boolean isValid() { return valid; }
        public boolean isFailure() { return !valid; }
        @Nullable public String getError() { return error; }
        @Nullable public String getErrorMessage() { return error; }  // Alias für getError
        @Nullable public String getErrorKey() { return errorKey; }
        @Nullable public Object[] getErrorArgs() { return errorArgs != null ? errorArgs.clone() : null; }
        @Nullable public String getSanitizedValue() { return sanitizedValue; }

    }

    public static Result validateNPCName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return Result.failure("validation.npc.name_empty");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NPC_NAME_LENGTH) {
            return Result.failure("validation.npc.max_length", MAX_NPC_NAME_LENGTH);
        }
        if (trimmed.length() < 2) {
            return Result.failure("validation.npc.min_length");
        }
        if (!ALLOWED_NAME_PATTERN.matcher(trimmed).matches()) {
            return Result.failure("validation.npc.invalid_characters");
        }
        if (containsDangerousPatterns(trimmed)) {
            return Result.failure("validation.npc.dangerous_pattern");
        }
        return Result.success(trimmed);
    }

    public static Result validatePlotName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return Result.failure("validation.plot.name_empty");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_PLOT_NAME_LENGTH) {
            return Result.failure("validation.plot.max_length", MAX_PLOT_NAME_LENGTH);
        }
        if (!ALLOWED_NAME_PATTERN.matcher(trimmed).matches()) {
            return Result.failure("validation.plot.invalid_characters");
        }
        return Result.success(trimmed);
    }

    /**
     * Validiert Territory-Namen
     * SICHERHEIT: Verhindert DoS durch überlange Strings
     */
    public static Result validateTerritoryName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return Result.success("");  // Leerer Name ist erlaubt
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_TERRITORY_NAME_LENGTH) {
            return Result.failure("validation.territory.max_length", MAX_TERRITORY_NAME_LENGTH);
        }
        if (!ALLOWED_NAME_PATTERN.matcher(trimmed).matches()) {
            return Result.failure("validation.territory.invalid_characters");
        }
        if (containsDangerousPatterns(trimmed)) {
            return Result.failure("validation.territory.dangerous_pattern");
        }
        return Result.success(trimmed);
    }

    /**
     * Validiert Skin-Dateinamen
     * SICHERHEIT: Verhindert Path Traversal Angriffe
     */
    public static Result validateSkinFileName(@Nullable String filename) {
        if (filename == null || filename.isEmpty()) {
            return Result.success("");
        }
        String trimmed = filename.trim();
        if (trimmed.length() > MAX_SKIN_FILE_LENGTH) {
            return Result.failure("validation.skin.filename_too_long");
        }
        if (!ALLOWED_FILENAME_PATTERN.matcher(trimmed).matches()) {
            return Result.failure("validation.skin.invalid_characters");
        }
        // SICHERHEIT: Verhindere Path Traversal
        if (trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
            return Result.failure("validation.skin.path_characters");
        }
        // SICHERHEIT: Blockiere System-Dateien
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if ("con".equals(lower) || "prn".equals(lower) || "aux".equals(lower) ||
            "nul".equals(lower) || lower.startsWith("com") || lower.startsWith("lpt")) {
            return Result.failure("validation.skin.reserved_filename");
        }
        return Result.success(trimmed);
    }

    public static Result validateBlockPos(@Nullable BlockPos pos) {
        if (pos == null) {
            return Result.failure("validation.position.null");
        }
        if (Math.abs(pos.getX()) > MAX_COORDINATE || Math.abs(pos.getZ()) > MAX_COORDINATE) {
            return Result.failure("validation.position.out_of_bounds");
        }
        if (pos.getY() < MIN_Y || pos.getY() > MAX_Y) {
            return Result.failure("validation.position.y_out_of_bounds");
        }
        return Result.success();
    }

    public static Result validatePlotRegion(@Nullable BlockPos pos1, @Nullable BlockPos pos2) {
        Result r1 = validateBlockPos(pos1);
        if (!r1.isValid()) return r1;
        Result r2 = validateBlockPos(pos2);
        if (!r2.isValid()) return r2;

        int dx = Math.abs(pos1.getX() - pos2.getX());
        int dz = Math.abs(pos1.getZ() - pos2.getZ());
        if (dx > 10000 || dz > 10000) {
            return Result.failure("validation.plot.region_too_large");
        }
        return Result.success();
    }

    private static boolean containsDangerousPatterns(String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        if (lower.contains("'--") || lower.contains("'; drop") || lower.contains("1=1")) return true;
        if (lower.contains("<script") || lower.contains("javascript:")) return true;
        if (lower.contains("/op ") || lower.contains("/gamemode") || lower.contains("/execute")) return true;
        for (char c : input.toCharArray()) {
            if (c < 32 && c != '\n' && c != '\r' && c != '\t') return true;
        }
        return false;
    }

    // ═══════════════════════════════════════════════════════════
    // ALIAS-METHODEN für Rückwärtskompatibilität (geben ValidationResult zurück)
    // ═══════════════════════════════════════════════════════════

    /**
     * Alias für validatePlotName - gibt ValidationResult zurück
     */
    public static ValidationResult validateName(@Nullable String name) {
        return ValidationResult.from(validatePlotName(name));
    }

    /**
     * Alias für validateAmount (double) - gibt ValidationResult zurück
     */
    public static ValidationResult validatePrice(double price) {
        return ValidationResult.from(validateAmountInternal(price));
    }

    /**
     * validateAmount mit ValidationResult Rückgabe für Rückwärtskompatibilität
     */
    public static ValidationResult validateAmount(double amount) {
        return ValidationResult.from(validateAmountInternal(amount));
    }

    /**
     * Validiert Prozentsätze (0-100)
     */
    public static ValidationResult validatePercentage(int percentage) {
        if (percentage < 0) {
            return ValidationResult.failure("validation.percentage.negative");
        }
        if (percentage > 100) {
            return ValidationResult.failure("validation.percentage.too_large");
        }
        return ValidationResult.success();
    }

    /**
     * Interne Implementierung von validateAmount
     */
    private static Result validateAmountInternal(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) {
            return Result.failure("validation.amount.invalid");
        }
        if (amount < 0) {
            return Result.failure("validation.amount.negative");
        }
        if (amount > MAX_AMOUNT) {
            return Result.failure("validation.amount.too_large");
        }
        return Result.success();
    }

    private InputValidation() {
        throw new UnsupportedOperationException("Utility class");
    }
}
