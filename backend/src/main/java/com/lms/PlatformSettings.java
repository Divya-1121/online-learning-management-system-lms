package com.lms;

import jakarta.persistence.*;

/** Single-row table (id = 1) holding platform-wide configuration managed by administrators. */
@Entity
@Table(name = "platform_settings")
class PlatformSettings {
    @Id
    Long id = 1L;

    String platformName = "GU_LMS";
    boolean allowSelfEnrollment = true;
    boolean maintenanceMode;
    String timezone = "Asia/Calcutta";

    /** Required by JPA. */
    public PlatformSettings() {}

    public Long getId() { return id; }
    public String getPlatformName() { return platformName; }
    public boolean isAllowSelfEnrollment() { return allowSelfEnrollment; }
    public boolean isMaintenanceMode() { return maintenanceMode; }
    public String getTimezone() { return timezone; }

    public void setPlatformName(String platformName) { this.platformName = platformName; }
    public void setAllowSelfEnrollment(boolean allowSelfEnrollment) { this.allowSelfEnrollment = allowSelfEnrollment; }
    public void setMaintenanceMode(boolean maintenanceMode) { this.maintenanceMode = maintenanceMode; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
}
