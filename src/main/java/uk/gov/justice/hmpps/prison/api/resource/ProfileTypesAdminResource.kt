package uk.gov.justice.hmpps.prison.api.resource

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.hmpps.prison.api.model.ErrorResponse
import uk.gov.justice.hmpps.prison.api.model.UpdateProfileTypeRequest
import uk.gov.justice.hmpps.prison.service.ProfileTypesAdminService

@RestController
@Tag(name = "profile-types")
@RequestMapping("\${api.base.path}/profile-types")
class ProfileTypesAdminResource(private val profileTypesAdminService: ProfileTypesAdminService) {

  @ApiResponses(
    ApiResponse(responseCode = "204", description = "No Content"),
    ApiResponse(responseCode = "400", description = "Bad Request", content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]),
    ApiResponse(responseCode = "401", description = "Unauthorized", content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]),
    ApiResponse(responseCode = "403", description = "Forbidden", content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]),
    ApiResponse(responseCode = "404", description = "Not Found", content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]),
  )
  @Operation(
    summary = "Update whether a profile type is active",
    description = "Activates or deactivates an existing profile type. Requires PRISON_API__PROFILE_TYPES_RW.",
  )
  @PreAuthorize("hasRole('PRISON_API__PROFILE_TYPES_RW')")
  @PatchMapping("/{profileType}", consumes = ["application/json"])
  @ResponseStatus(HttpStatus.NO_CONTENT)
  fun updateProfileType(
    @PathVariable
    @Parameter(description = "Profile type code", example = "SMOKE")
    profileType: String,
    @RequestBody
    request: UpdateProfileTypeRequest,
  ) = profileTypesAdminService.updateActive(profileType, request.active)
}
