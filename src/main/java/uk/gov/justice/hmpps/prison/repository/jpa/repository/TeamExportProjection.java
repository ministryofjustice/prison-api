package uk.gov.justice.hmpps.prison.repository.jpa.repository;

import java.time.LocalDateTime;

public interface TeamExportProjection {
    Long getTeamId();
    String getTeamCode();
    String getDescription();
    String getCategory();
    Long getListSequence();
    String getActiveFlag();
    LocalDateTime getExpiryDate();
    String getCreateUserId();
    String getModifyUserId();
    LocalDateTime getModifyDatetime();
    LocalDateTime getCreateDatetime();
    String getAreaCode();
    String getAgencyLocationId();
    Long getQueueClusterId();
}
