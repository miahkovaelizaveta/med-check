package by.bsuir.medcheck.common.exception;

public class EntityNotFoundException extends AppException {

    public EntityNotFoundException(String message) {
        super(ErrorCode.ENTITY_NOT_FOUND, message);
    }
}