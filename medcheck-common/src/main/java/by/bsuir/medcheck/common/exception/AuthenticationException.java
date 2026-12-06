package by.bsuir.medcheck.common.exception;

public class AuthenticationException extends AppException {

    public AuthenticationException(String message) {
        super(ErrorCode.AUTHENTICATION_FAILED, message);
    }
}