package by.bsuir.medcheck.common.exception;

public class DuplicateEntityException extends AppException {

    public DuplicateEntityException(String message) {
        super(ErrorCode.DUPLICATE_ENTITY, message);
    }
}