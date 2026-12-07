package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record ChangePasswordRequest(
        String currentPassword,
        String newPassword
) implements Serializable {
}