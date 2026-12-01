package uk.gov.justice.hmpps.prison.repository.jpa.repository

import java.time.LocalDateTime

interface TeamExportProjection {
  val teamId: Long
  val teamCode: String
  val description: String
  val category: String
  val listSequence: Long?
  val activeFlag: String
  val expiryDate: LocalDateTime?
  val createUserId: String
  val modifyUserId: String?
  val modifyDatetime: LocalDateTime?
  val createDatetime: LocalDateTime
  val areaCode: String?
  val agencyLocationId: String?
  val queueClusterId: Long?
}
