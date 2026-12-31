package uk.gov.justice.hmpps.prison.api.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonSetter
import com.fasterxml.jackson.annotation.Nulls
import io.swagger.v3.oas.annotations.media.Schema

data class UpdateProfileTypeRequest(
  @param:JsonProperty(value = "active", required = true)
  @param:JsonSetter(nulls = Nulls.FAIL)
  @field:Schema(description = "Whether the profile type is active", requiredMode = Schema.RequiredMode.REQUIRED)
  val active: Boolean,
)
