
package by.bsuir.medcheck.client.ui;

import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.DrugDto;
import by.bsuir.medcheck.common.dto.UserProfileDto;
import by.bsuir.medcheck.common.model.RoleCode;

public class ClientSessionModel {

    private UserProfileDto currentUser;
    private CheckReportDto lastReport;
    private DrugDto preselectedDrugForCheck;

    public UserProfileDto getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(UserProfileDto currentUser) {
        this.currentUser = currentUser;
    }

    public boolean isAdmin() {
        return currentUser != null && currentUser.role() == RoleCode.ADMIN;
    }

    public CheckReportDto getLastReport() {
        return lastReport;
    }

    public void setLastReport(CheckReportDto lastReport) {
        this.lastReport = lastReport;
    }

    public DrugDto getPreselectedDrugForCheck() {
        return preselectedDrugForCheck;
    }

    public void setPreselectedDrugForCheck(DrugDto preselectedDrugForCheck) {
        this.preselectedDrugForCheck = preselectedDrugForCheck;
    }

    public void clear() {
        this.currentUser = null;
        this.lastReport = null;
        this.preselectedDrugForCheck = null;
    }
}