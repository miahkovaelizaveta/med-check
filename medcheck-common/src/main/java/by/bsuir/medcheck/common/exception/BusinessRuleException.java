package by.bsuir.medcheck.common.exception;

public class BusinessRuleException extends AppException {

    public BusinessRuleException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}