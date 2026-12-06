package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record SearchRequest(String query) implements Serializable {
}