
package by.bsuir.medcheck.client.network;

import by.bsuir.medcheck.common.exception.AppException;
import by.bsuir.medcheck.common.exception.ErrorCode;

public class ServerRequestException extends AppException {

    public ServerRequestException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}