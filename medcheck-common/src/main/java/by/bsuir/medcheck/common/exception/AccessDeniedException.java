package by.bsuir.medcheck.common.exception;

public class AccessDeniedException extends AppException {

    public AccessDeniedException(String message) {
        super(ErrorCode.ACCESS_DENIED, message);
    }
}