package uk.gov.justice.hmpps.prison.repository.jpa.repository

import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Repository
import uk.gov.justice.hmpps.prison.repository.jpa.model.Team

@Repository
interface TeamRepository : CrudRepository<Team, Long> {
  @Query(
    value = """
      SELECT TEAM_ID AS "teamId", TEAM_CODE AS "teamCode", DESCRIPTION AS "description",
             CATEGORY AS "category", LIST_SEQ AS "listSequence", ACTIVE_FLAG AS "activeFlag",
             CAST(EXPIRY_DATE AS TIMESTAMP) AS "expiryDate", CREATE_USER_ID AS "createUserId",
             MODIFY_USER_ID AS "modifyUserId", MODIFY_DATETIME AS "modifyDatetime",
             CREATE_DATETIME AS "createDatetime", AREA_CODE AS "areaCode",
             AGY_LOC_ID AS "agencyLocationId", QUEUE_CLUSTER_ID AS "queueClusterId"
      FROM TEAMS
      ORDER BY TEAM_ID
    """,
    nativeQuery = true,
  )
  fun findTeamsForExport(): List<TeamExportProjection>
}
