package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record LoginRequest(String login, String password) implements Serializable {
}