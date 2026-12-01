package uk.gov.justice.hmpps.prison.service

import org.springframework.stereotype.Service
import uk.gov.justice.hmpps.prison.api.model.TeamExport
import uk.gov.justice.hmpps.prison.repository.jpa.repository.TeamExportProjection
import uk.gov.justice.hmpps.prison.repository.jpa.repository.TeamRepository

@Service
class TeamExportService(private val repository: TeamRepository) {
  fun getTeams(): List<TeamExport> = repository.findTeamsForExport().map(TeamExportProjection::toDto)
}

private fun TeamExportProjection.toDto() = TeamExport(
  teamId = teamId,
  teamCode = teamCode,
  description = description,
  category = category,
  listSequence = listSequence,
  activeFlag = activeFlag,
  expiryDate = expiryDate,
  createUserId = createUserId,
  modifyUserId = modifyUserId,
  modifyDatetime = modifyDatetime,
  createDatetime = createDatetime,
  areaCode = areaCode,
  agencyLocationId = agencyLocationId,
  queueClusterId = queueClusterId,
)
