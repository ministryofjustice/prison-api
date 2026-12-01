package uk.gov.justice.hmpps.prison.service

import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import uk.gov.justice.hmpps.prison.api.model.TeamExport
import uk.gov.justice.hmpps.prison.api.model.TeamExportPage
import uk.gov.justice.hmpps.prison.repository.jpa.repository.TeamExportProjection
import uk.gov.justice.hmpps.prison.repository.jpa.repository.TeamRepository
import java.time.LocalDateTime

@Service
class TeamExportService(private val repository: TeamRepository) {
  fun getTeams(afterTeamId: Long?, from: LocalDateTime?, to: LocalDateTime?, size: Int): TeamExportPage {
    val pageable = PageRequest.of(0, size + 1)
    val rows = if (from != null && to != null) {
      repository.findTeamsForExport(afterTeamId ?: Long.MIN_VALUE, from, to, pageable)
    } else {
      repository.findTeamsForExport(afterTeamId ?: Long.MIN_VALUE, pageable)
    }
    val content = rows.take(size).map(TeamExportProjection::toDto)
    return TeamExportPage(content, if (rows.size > size) content.last().teamId else null)
  }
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
