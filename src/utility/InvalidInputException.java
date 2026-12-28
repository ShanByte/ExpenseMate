package utility;

/**
 * User-defined exception representing invalid user input in ExpenseMate forms and filters.
 * Extends IllegalArgumentException so existing validation catches remain compatible
 * while preserving the specific field name for clearer feedback and viva explanation.
 */
public class InvalidInputException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    private final String fieldName;

    public InvalidInputException(String message) {
        this("Input", message);
    }

    public InvalidInputException(String fieldName, String message) {
        super(message);
        this.fieldName = (fieldName == null || fieldName.isBlank()) ? "Input" : fieldName;
    }

    public String getFieldName() {
        return fieldName;
    }
}
