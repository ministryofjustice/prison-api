package uk.gov.justice.hmpps.prison.api.resource

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.hmpps.prison.api.model.ErrorResponse
import uk.gov.justice.hmpps.prison.api.model.TeamExport
import uk.gov.justice.hmpps.prison.core.SlowReportQuery
import uk.gov.justice.hmpps.prison.service.TeamExportService

@RestController
@Tag(name = "nomis-exit")
@RequestMapping(value = ["\${api.base.path}/nomis-exit"], produces = ["application/json"])
@PreAuthorize("hasRole('PRISON_API__NOMIS_EXIT__RO')")
class TeamExportResource(private val service: TeamExportService) {
  @GetMapping("/teams")
  @Operation(
    summary = "Export teams for NOMIS exit",
    description = """Requires ROLE_PRISON_API__NOMIS_EXIT__RO. Returns all non-audit TEAMS columns,
      ordered by TEAM_ID, including inactive teams. Returns the full dataset for the consumer to upsert.
      Timestamps have no timezone. Reads use a replica which may lag. Deletions are not reported.""",
    responses = [
      ApiResponse(responseCode = "200", description = "All teams"),
      ApiResponse(responseCode = "401", description = "Unauthorized", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
      ApiResponse(responseCode = "403", description = "Missing export role", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
    ],
  )
  @SlowReportQuery
  fun getTeams(): List<TeamExport> = service.getTeams()
}
