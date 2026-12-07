package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.model.CheckStatus;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

public final class CheckReportDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Long checkId;
    private final Long newDrugId;
    private final String newDrugName;
    private final Instant checkedAt;
    private final String catalogVersion;
    private final CheckStatus status;
    private final String disclaimer;
    private final List<CheckItemDto> items;
    private final List<CheckResultItemDto> results;
    private final List<MedicationFindingGroupDto> groupedFindings;

    @JsonCreator
    public CheckReportDto(
            @JsonProperty("checkId") Long checkId,
            @JsonProperty("newDrugId") Long newDrugId,
            @JsonProperty("newDrugName") String newDrugName,
            @JsonProperty("checkedAt") Instant checkedAt,
            @JsonProperty("catalogVersion") String catalogVersion,
            @JsonProperty("status") CheckStatus status,
            @JsonProperty("disclaimer") String disclaimer,
            @JsonProperty("items") List<CheckItemDto> items,
            @JsonProperty("results") List<CheckResultItemDto> results,
            @JsonProperty("groupedFindings") List<MedicationFindingGroupDto> groupedFindings) {
        this.checkId = checkId;
        this.newDrugId = newDrugId;
        this.newDrugName = newDrugName;
        this.checkedAt = checkedAt;
        this.catalogVersion = catalogVersion;
        this.status = status;
        this.disclaimer = disclaimer;
        this.items = items != null ? List.copyOf(items) : List.of();
        this.results = results != null ? List.copyOf(results) : List.of();
        this.groupedFindings = groupedFindings != null ? List.copyOf(groupedFindings) : List.of();
    }

    public Long getCheckId() {
        return checkId;
    }

    public Long getNewDrugId() {
        return newDrugId;
    }

    public String getNewDrugName() {
        return newDrugName;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public String getCatalogVersion() {
        return catalogVersion;
    }

    public CheckStatus getStatus() {
        return status;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public List<CheckItemDto> getItems() {
        return items;
    }

    public List<CheckResultItemDto> getResults() {
        return results;
    }

    public List<MedicationFindingGroupDto> getGroupedFindings() {
        return groupedFindings;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Long checkId;
        private Long newDrugId;
        private String newDrugName;
        private Instant checkedAt;
        private String catalogVersion;
        private CheckStatus status;
        private String disclaimer;
        private List<CheckItemDto> items = List.of();
        private List<CheckResultItemDto> results = List.of();
        private List<MedicationFindingGroupDto> groupedFindings = List.of();

        private Builder() {
        }

        public Builder checkId(Long checkId) {
            this.checkId = checkId;
            return this;
        }

        public Builder newDrugId(Long newDrugId) {
            this.newDrugId = newDrugId;
            return this;
        }

        public Builder newDrugName(String newDrugName) {
            this.newDrugName = newDrugName;
            return this;
        }

        public Builder checkedAt(Instant checkedAt) {
            this.checkedAt = checkedAt;
            return this;
        }

        public Builder catalogVersion(String catalogVersion) {
            this.catalogVersion = catalogVersion;
            return this;
        }

        public Builder status(CheckStatus status) {
            this.status = status;
            return this;
        }

        public Builder disclaimer(String disclaimer) {
            this.disclaimer = disclaimer;
            return this;
        }

        public Builder items(List<CheckItemDto> items) {
            this.items = items;
            return this;
        }

        public Builder results(List<CheckResultItemDto> results) {
            this.results = results;
            return this;
        }

        public Builder groupedFindings(List<MedicationFindingGroupDto> groupedFindings) {
            this.groupedFindings = groupedFindings;
            return this;
        }

        public CheckReportDto build() {
            return new CheckReportDto(
                    checkId, newDrugId, newDrugName, checkedAt, catalogVersion,
                    status, disclaimer, items, results, groupedFindings
            );
        }
    }
}