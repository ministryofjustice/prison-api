package uk.gov.justice.hmpps.prison.api.resource.impl

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import uk.gov.justice.hmpps.prison.api.model.TeamExport
import uk.gov.justice.hmpps.prison.repository.jpa.repository.TeamRepository
import uk.gov.justice.hmpps.prison.util.builders.TeamBuilder
import uk.gov.justice.hmpps.test.kotlin.auth.WithMockAuthUser
import java.time.LocalDateTime

@WithMockAuthUser("TEST")
class TeamExportResourceIntTest : ResourceTest() {
  @Autowired
  private lateinit var jdbc: JdbcTemplate

  @Autowired
  private lateinit var teamRepository: TeamRepository

  private val role = listOf("ROLE_PRISON_API__NOMIS_EXIT__RO")
  private val teamIds = mutableListOf<Long>()

  @BeforeEach
  fun setUp() {
    listOf("AW41-1", "AW41-2").forEach { code ->
      val team = TeamBuilder().save(dataLoader).apply {
        this.code = code
        description = "Test team"
      }
      teamIds += team.id
      teamRepository.save(team)
    }
  }

  @AfterEach
  fun tearDown() {
    teamIds.forEach { id ->
      jdbc.update("UPDATE TEAMS SET CATEGORY = 'MANAGE', AREA_CODE = 'LON', AGY_LOC_ID = 'MDI' WHERE TEAM_ID = ?", id)
    }
    teamRepository.deleteAllById(teamIds)
  }

  @Test
  fun `requires the export role`() {
    webTestClient.get().uri("/api/nomis-exit/teams").exchange().expectStatus().isUnauthorized
    webTestClient.get().uri("/api/nomis-exit/teams")
      .headers(setAuthorisation(listOf("ROLE_INVALID")))
      .exchange().expectStatus().isForbidden
  }

  @Test
  fun `client credentials require the export role`() {
    webTestClient.get().uri("/api/nomis-exit/teams")
      .headers(setClientAuthorisation(emptyList()))
      .exchange().expectStatus().isForbidden
    webTestClient.get().uri("/api/nomis-exit/teams")
      .headers(setClientAuthorisation(role))
      .exchange().expectStatus().isOk
  }

  @Test
  fun `exports every team in key order with source values and no joins`() {
    val id = teamIds.first()
    jdbc.update(
      """UPDATE TEAMS SET CATEGORY = 'UNKNOWN', LIST_SEQ = 7, ACTIVE_FLAG = 'N',
         EXPIRY_DATE = TIMESTAMP '2020-05-01 12:34:56', CREATE_USER_ID = 'TEST',
         CREATE_DATETIME = TIMESTAMP '2020-01-01 10:00:00.123456789', MODIFY_USER_ID = 'MODIFIER',
         MODIFY_DATETIME = TIMESTAMP '2020-01-03 12:34:56.123456789', AREA_CODE = 'AREA',
         AGY_LOC_ID = 'NOLOC', QUEUE_CLUSTER_ID = 42 WHERE TEAM_ID = ?""",
      id,
    )

    val result = getTeams()
    assertThat(result.map { it.teamId }).containsExactlyElementsOf(
      jdbc.queryForList("SELECT TEAM_ID FROM TEAMS ORDER BY TEAM_ID", Long::class.java),
    )
    assertThat(result.single { it.teamId == id }).isEqualTo(
      TeamExport(
        teamId = id,
        teamCode = "AW41-1",
        description = "Test team",
        category = "UNKNOWN",
        listSequence = 7,
        activeFlag = "N",
        expiryDate = LocalDateTime.parse("2020-05-01T12:34:56"),
        createUserId = "TEST",
        modifyUserId = "MODIFIER",
        modifyDatetime = LocalDateTime.parse("2020-01-03T12:34:56.123456789"),
        createDatetime = LocalDateTime.parse("2020-01-01T10:00:00.123456789"),
        areaCode = "AREA",
        agencyLocationId = "NOLOC",
        queueClusterId = 42,
      ),
    )

    webTestClient.get().uri("/api/nomis-exit/teams")
      .headers(setAuthorisation(role))
      .exchange().expectStatus().isOk
      .expectBody()
      .jsonPath("$[*].auditTimestamp").doesNotExist()
  }

  @Test
  fun `exports nullable fields without substitutes`() {
    val id = teamIds.first()
    jdbc.update(
      """UPDATE TEAMS SET LIST_SEQ = NULL, EXPIRY_DATE = NULL, MODIFY_USER_ID = NULL, MODIFY_DATETIME = NULL,
         AREA_CODE = NULL, AGY_LOC_ID = NULL, QUEUE_CLUSTER_ID = NULL WHERE TEAM_ID = ?""",
      id,
    )

    val team = getTeams().single { it.teamId == id }
    assertThat(team.listSequence).isNull()
    assertThat(team.expiryDate).isNull()
    assertThat(team.modifyUserId).isNull()
    assertThat(team.modifyDatetime).isNull()
    assertThat(team.areaCode).isNull()
    assertThat(team.agencyLocationId).isNull()
    assertThat(team.queueClusterId).isNull()
  }

  private fun getTeams(): List<TeamExport> = webTestClient.get()
    .uri("/api/nomis-exit/teams")
    .headers(setAuthorisation(role))
    .exchange().expectStatus().isOk
    .expectBodyList(TeamExport::class.java)
    .returnResult().responseBody!!
}
