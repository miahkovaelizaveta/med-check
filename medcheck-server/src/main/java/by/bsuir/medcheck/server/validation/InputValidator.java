package by.bsuir.medcheck.server.validation;

import by.bsuir.medcheck.common.exception.ValidationException;

public final class InputValidator {

    private InputValidator() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Field '" + fieldName + "' must not be blank");
        }
        return value.trim();
    }

    public static String requireLength(String value, String fieldName, int minLen, int maxLen) {
        String trimmed = requireNonBlank(value, fieldName);
        if (trimmed.length() < minLen || trimmed.length() > maxLen) {
            throw new ValidationException(
                    "Field '" + fieldName + "' length must be between " + minLen + " and " + maxLen
            );
        }
        return trimmed;
    }

    public static void requirePassword(String password, String fieldName) {
        if (password == null || password.length() < 6 || password.length() > 100) {
            throw new ValidationException("Field '" + fieldName + "' must be 6..100 characters long");
        }
    }

    public static Long requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new ValidationException("Field '" + fieldName + "' must be a positive ID");
        }
        return id;
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new ValidationException("Field '" + fieldName + "' must not be null");
        }
        return value;
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}