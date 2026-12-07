package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record UpdateProfileRequest(String displayName) implements Serializable {
}