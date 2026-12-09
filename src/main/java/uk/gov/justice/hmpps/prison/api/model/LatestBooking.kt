package uk.gov.justice.hmpps.prison.api.model

data class LatestBooking(
  val offenderNo: String,
  val bookingId: Long?,
)
