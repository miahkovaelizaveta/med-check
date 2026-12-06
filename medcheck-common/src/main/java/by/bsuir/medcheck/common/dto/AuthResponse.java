package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record AuthResponse(
        String authToken,
        UserProfileDto profile
) implements Serializable {
}