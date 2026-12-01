package uk.gov.justice.hmpps.prison.api.resource

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.hmpps.prison.api.model.ErrorResponse
import uk.gov.justice.hmpps.prison.api.model.TeamExportPage
import uk.gov.justice.hmpps.prison.core.SlowReportQuery
import uk.gov.justice.hmpps.prison.service.BadRequestException
import uk.gov.justice.hmpps.prison.service.TeamExportService
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

@RestController
@Tag(name = "nomis-exit")
@RequestMapping(value = ["\${api.base.path}/nomis-exit"], produces = ["application/json"])
@PreAuthorize("hasRole('PRISON_API__NOMIS_EXIT__RO')")
class TeamExportResource(private val service: TeamExportService) {
  @GetMapping("/teams")
  @Operation(
    summary = "Export teams for NOMIS exit",
    description = """Requires ROLE_PRISON_API__NOMIS_EXIT__RO. Returns all non-audit TEAMS columns,
      ordered by TEAM_ID, including inactive teams. For a daily window supply both from and to:
      rows created or modified on or after from and before to are returned. Timestamps have no timezone.
      Pass nextAfterTeamId as afterTeamId on the next request, keeping the window unchanged.
      Reads use a replica which may lag. Pages are not a database snapshot. Concurrent or backdated changes and late commits may be missed;
      the consumer must use overlapping windows and repeat full reconciliation scans. Deletions are not reported.""",
    responses = [
      ApiResponse(responseCode = "200", description = "Page of teams"),
      ApiResponse(responseCode = "400", description = "Invalid request", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
      ApiResponse(responseCode = "401", description = "Unauthorized", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
      ApiResponse(responseCode = "403", description = "Missing export role", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
    ],
  )
  @SlowReportQuery
  fun getTeams(
    @RequestParam(required = false)
    @Parameter(description = "Exclusive TEAM_ID cursor returned by the previous page")
    afterTeamId: Long?,
    @RequestParam(defaultValue = "100")
    @Parameter(description = "Maximum records per page, between 1 and 1000")
    size: Int,
    @RequestParam(required = false)
    @Parameter(description = "Inclusive ISO local creation or modification timestamp, without timezone or offset", example = "2026-01-02T00:00:00")
    from: String?,
    @RequestParam(required = false)
    @Parameter(description = "Exclusive ISO local creation or modification timestamp, without timezone or offset", example = "2026-01-03T00:00:00")
    to: String?,
  ): TeamExportPage {
    val fromDate = parseLocalDateTime(from)
    val toDate = parseLocalDateTime(to)
    if (size !in 1..1000 || (fromDate == null) != (toDate == null) || (fromDate != null && toDate != null && !fromDate.isBefore(toDate))) {
      throw BadRequestException("Size must be 1 to 1000 and from/to must be an increasing pair")
    }
    return service.getTeams(afterTeamId, fromDate, toDate, size)
  }

  private fun parseLocalDateTime(value: String?): LocalDateTime? = value?.let {
    try {
      LocalDateTime.parse(it)
    } catch (_: DateTimeParseException) {
      throw BadRequestException("from/to must be ISO local date-times without a timezone or offset")
    }
  }
}
