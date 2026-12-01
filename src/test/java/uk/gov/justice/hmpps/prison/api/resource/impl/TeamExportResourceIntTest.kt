package uk.gov.justice.hmpps.prison.api.resource.impl

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import uk.gov.justice.hmpps.prison.api.model.TeamExportPage
import uk.gov.justice.hmpps.prison.repository.jpa.repository.TeamRepository
import uk.gov.justice.hmpps.prison.util.builders.TeamBuilder
import uk.gov.justice.hmpps.test.kotlin.auth.WithMockAuthUser
import java.sql.Timestamp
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
    insertTeam("AW41-1", "N", "2020-01-01T10:00:00.123456", null)
    insertTeam("AW41-2", "Y", "2020-01-02T00:00:00", "2020-01-03T00:00:00")
    insertTeam("AW41-3", "Y", "2020-01-03T00:00:00", null)
    insertTeam("AW41-4", "Y", "2020-01-04T00:00:00", null)
  }

  @AfterEach
  fun tearDown() {
    teamIds.forEach(::restoreReferences)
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
    webTestClient.get().uri("/api/nomis-exit/teams?afterTeamId=${teamIds.last()}")
      .headers(setClientAuthorisation(role))
      .exchange().expectStatus().isOk
  }

  @Test
  fun `exports source values without joins and pages by team id`() {
    val (firstId, secondId, thirdId, fourthId) = teamIds
    jdbc.update(
      """UPDATE TEAMS SET LIST_SEQ = 7, EXPIRY_DATE = DATE '2020-05-01', MODIFY_USER_ID = 'MODIFIER',
         MODIFY_DATETIME = TIMESTAMP '2020-01-03 12:34:56.123456', AREA_CODE = 'AREA',
         AGY_LOC_ID = 'NOLOC', QUEUE_CLUSTER_ID = 42 WHERE TEAM_ID = ?""",
      firstId,
    )
    webTestClient.get()
      .uri("/api/nomis-exit/teams?afterTeamId=${firstId - 1}&size=2")
      .headers(setAuthorisation(role))
      .exchange().expectStatus().isOk
      .expectBody()
      .jsonPath("$.content.length()").isEqualTo(2)
      .jsonPath("$.content[0].teamId").isEqualTo(firstId)
      .jsonPath("$.content[0].teamCode").isEqualTo("AW41-1")
      .jsonPath("$.content[0].description").isEqualTo("Test team")
      .jsonPath("$.content[0].category").isEqualTo("UNKNOWN")
      .jsonPath("$.content[0].listSequence").isEqualTo(7)
      .jsonPath("$.content[0].activeFlag").isEqualTo("N")
      .jsonPath("$.content[0].expiryDate").isEqualTo("2020-05-01T00:00:00")
      .jsonPath("$.content[0].createUserId").isEqualTo("TEST")
      .jsonPath("$.content[0].createDatetime").isEqualTo("2020-01-01T10:00:00.123456")
      .jsonPath("$.content[0].modifyUserId").isEqualTo("MODIFIER")
      .jsonPath("$.content[0].modifyDatetime").isEqualTo("2020-01-03T12:34:56.123456")
      .jsonPath("$.content[0].areaCode").isEqualTo("AREA")
      .jsonPath("$.content[0].agencyLocationId").isEqualTo("NOLOC")
      .jsonPath("$.content[0].queueClusterId").isEqualTo(42)
      .jsonPath("$.content[0].auditTimestamp").doesNotExist()
      .jsonPath("$.nextAfterTeamId").isEqualTo(secondId)

    restoreReferences(firstId)
    teamRepository.deleteById(firstId)
    webTestClient.get()
      .uri("/api/nomis-exit/teams?afterTeamId=$secondId&size=2")
      .headers(setAuthorisation(role))
      .exchange().expectStatus().isOk
      .expectBody()
      .jsonPath("$.content.length()").isEqualTo(2)
      .jsonPath("$.content[0].teamId").isEqualTo(thirdId)
      .jsonPath("$.content[1].teamId").isEqualTo(fourthId)
      .jsonPath("$.content[0].agencyLocationId").isEmpty
      .jsonPath("$.content[0].modifyDatetime").isEmpty
      .jsonPath("$.nextAfterTeamId").isEmpty
  }

  @Test
  fun `window includes creation or modification at the lower bound but excludes the upper bound`() {
    val (firstId, secondId, thirdId) = teamIds
    webTestClient.get()
      .uri("/api/nomis-exit/teams?afterTeamId=${firstId - 1}&from=2020-01-03T00:00:00&to=2020-01-04T00:00:00")
      .headers(setAuthorisation(role))
      .exchange().expectStatus().isOk
      .expectBody()
      .jsonPath("$.content.length()").isEqualTo(2)
      .jsonPath("$.content[0].teamId").isEqualTo(secondId)
      .jsonPath("$.content[1].teamId").isEqualTo(thirdId)
  }

  @Test
  fun `returns empty pages and accepts the maximum page size`() {
    val empty = getPage("?afterTeamId=${teamIds.last()}&size=1000")
    assertThat(empty.content).isEmpty()
    assertThat(empty.nextAfterTeamId).isNull()

    val noneInWindow = getPage("?afterTeamId=${teamIds.first() - 1}&from=1900-01-01T00:00:00&to=1900-01-02T00:00:00")
    assertThat(noneInWindow.content).isEmpty()
    assertThat(noneInWindow.nextAfterTeamId).isNull()
  }

  @Test
  fun `pages can be retried and visit each team once in key order`() {
    val firstQuery = "?afterTeamId=${teamIds.first() - 1}&size=1"
    val first = getPage(firstQuery)
    assertThat(getPage(firstQuery)).isEqualTo(first)
    val found = first.content.map { it.teamId }.toMutableList()
    var cursor = first.nextAfterTeamId
    while (cursor != null) {
      val next = getPage("?afterTeamId=$cursor&size=1")
      found += next.content.map { it.teamId }
      cursor = next.nextAfterTeamId
    }
    assertThat(found).containsExactlyElementsOf(teamIds)
  }

  @Test
  fun `incremental window tests creation and modification independently at subsecond boundaries`() {
    insertTeam("AW41-5", "Y", "2020-01-01T00:00:00", "2020-01-04T00:00:00")
    insertTeam("AW41-6", "Y", "2020-01-01T00:00:00", "2020-01-03T23:59:59.999999")
    insertTeam("AW41-7", "Y", "2020-01-03T00:00:00", "2020-01-05T00:00:00")

    val result = getPage("?afterTeamId=${teamIds.first() - 1}&from=2020-01-03T00:00:00&to=2020-01-04T00:00:00")
    assertThat(result.content.map { it.teamId }).containsExactly(teamIds[1], teamIds[2], teamIds[5], teamIds[6])
    assertThat(result.nextAfterTeamId).isNull()
  }

  @Test
  fun `new rows ahead of cursor appear and a full rescan finds changes behind it`() {
    val (firstId, secondId, thirdId) = teamIds
    val window = "&from=2020-01-03T00:00:00&to=2020-01-04T00:00:00"
    val first = getPage("?afterTeamId=${firstId - 1}&size=1$window")
    assertThat(first.content.map { it.teamId }).containsExactly(secondId)
    assertThat(first.nextAfterTeamId).isEqualTo(secondId)

    jdbc.update("UPDATE TEAMS SET MODIFY_DATETIME = TIMESTAMP '2020-01-03 12:00:00' WHERE TEAM_ID = ?", firstId)
    insertTeam("AW41-5", "Y", "2020-01-03T10:00:00", null)
    val newId = teamIds.last()

    val next = getPage("?afterTeamId=$secondId&size=10$window")
    assertThat(next.content.map { it.teamId }).containsExactly(thirdId, newId)
    val rescan = getPage("?afterTeamId=${firstId - 1}&size=10$window")
    assertThat(rescan.content.map { it.teamId }).containsExactly(firstId, secondId, thirdId, newId)
  }

  @Test
  fun `exports nullable fields without substitutes and supports an initial request without a cursor`() {
    val id = teamIds.first()
    jdbc.update(
      """UPDATE TEAMS SET LIST_SEQ = NULL, EXPIRY_DATE = NULL, MODIFY_USER_ID = NULL, MODIFY_DATETIME = NULL,
         AREA_CODE = NULL, AGY_LOC_ID = NULL, QUEUE_CLUSTER_ID = NULL WHERE TEAM_ID = ?""",
      id,
    )
    val result = getPage("?from=2020-01-01T10:00:00.123456&to=2020-01-01T10:00:00.123457")
    val team = result.content.single { it.teamId == id }
    assertThat(team.listSequence).isNull()
    assertThat(team.expiryDate).isNull()
    assertThat(team.modifyUserId).isNull()
    assertThat(team.modifyDatetime).isNull()
    assertThat(team.areaCode).isNull()
    assertThat(team.agencyLocationId).isNull()
    assertThat(team.queueClusterId).isNull()
  }

  @Test
  fun `rejects invalid window and page size`() {
    listOf(
      "?from=2020-01-03T00:00:00",
      "?to=2020-01-03T00:00:00",
      "?from=2020-01-03T00:00:00&to=2020-01-03T00:00:00",
      "?from=2020-01-04T00:00:00&to=2020-01-03T00:00:00",
      "?from=not-a-date&to=2020-01-04T00:00:00",
      "?afterTeamId=not-a-number",
      "?size=not-a-number",
      "?size=-1",
      "?size=0",
      "?size=1001",
    ).forEach { query ->
      webTestClient.get().uri("/api/nomis-exit/teams$query")
        .headers(setAuthorisation(role))
        .exchange().expectStatus().isBadRequest
    }
  }

  @Test
  fun `rejects timestamps with offsets or time zones`() {
    listOf(
      "2020-01-03T00:00:00Z" to "2020-01-04T00:00:00",
      "2020-01-03T00:00:00" to "2020-01-04T00:00:00Z",
      "2020-01-03T00:00:00+01:00" to "2020-01-04T00:00:00",
      "2020-01-03T00:00:00" to "2020-01-04T00:00:00-01:00",
      "2020-01-03T00:00:00+01:00[Europe/London]" to "2020-01-04T00:00:00",
    ).forEach { (from, to) ->
      webTestClient.get().uri("/api/nomis-exit/teams?from={from}&to={to}", from, to)
        .headers(setAuthorisation(role))
        .exchange().expectStatus().isBadRequest
    }
  }

  private fun getPage(query: String): TeamExportPage = webTestClient.get()
    .uri("/api/nomis-exit/teams$query")
    .headers(setAuthorisation(role))
    .exchange().expectStatus().isOk
    .expectBody(TeamExportPage::class.java)
    .returnResult().responseBody!!

  private fun insertTeam(code: String, active: String, created: String, modified: String?) {
    val team = TeamBuilder().save(dataLoader).apply {
      this.code = code
      description = "Test team"
    }
    val id = team.id
    teamIds += id
    teamRepository.save(team)
    jdbc.update(
      """UPDATE TEAMS SET CATEGORY = 'UNKNOWN', AGY_LOC_ID = NULL, ACTIVE_FLAG = ?, CREATE_DATETIME = ?,
         CREATE_USER_ID = ?, MODIFY_DATETIME = ?, MODIFY_USER_ID = NULL WHERE TEAM_ID = ?""",
      active,
      Timestamp.valueOf(LocalDateTime.parse(created)),
      "TEST",
      modified?.let { Timestamp.valueOf(LocalDateTime.parse(it)) },
      id,
    )
  }

  private fun restoreReferences(id: Long) {
    jdbc.update("UPDATE TEAMS SET CATEGORY = 'MANAGE', AREA_CODE = 'LON', AGY_LOC_ID = 'MDI' WHERE TEAM_ID = ?", id)
  }
}
