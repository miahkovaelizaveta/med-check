package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record RegisterRequest(
        String login,
        String password,
        String displayName
) implements Serializable {
}