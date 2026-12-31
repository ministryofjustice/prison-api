package uk.gov.justice.hmpps.prison.api.resource.impl

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.context.jdbc.Sql
import uk.gov.justice.hmpps.prison.repository.jpa.repository.ProfileTypeRepository

@Sql(statements = ["INSERT INTO PROFILE_TYPES (PROFILE_TYPE, DESCRIPTION, LIST_SEQ, CODE_VALUE_TYPE, MODIFIED_DATE) VALUES ('PATCH_TEST', 'Profile type for PATCH tests', 99, 'CODE', CURRENT_DATE)"])
@Sql(statements = ["DELETE FROM PROFILE_TYPES WHERE PROFILE_TYPE = 'PATCH_TEST'"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class ProfileTypesAdminResourceIntTest : ResourceTest() {
  @Autowired
  private lateinit var profileTypeRepository: ProfileTypeRepository

  @Test
  fun `deactivates and reactivates the profile type`() {
    patchProfileType("""{"active":false}""").expectStatus().isNoContent
    assertThat(profileTypeRepository.findById("PATCH_TEST").orElseThrow().isActive).isFalse()

    patchProfileType("""{"active":true}""").expectStatus().isNoContent
    val profileType = profileTypeRepository.findById("PATCH_TEST").orElseThrow()
    assertThat(profileType.isActive).isTrue()
    assertThat(profileType.description).isEqualTo("Profile type for PATCH tests")
  }

  @ParameterizedTest
  @ValueSource(strings = ["{}", """{"active":null}"""])
  fun `rejects a missing or null active flag`(body: String) {
    patchProfileType(body).expectStatus().isBadRequest
    assertThat(profileTypeRepository.findById("PATCH_TEST").orElseThrow().isActive).isTrue()
  }

  @Test
  fun `returns not found for an unknown profile type`() {
    patchProfileType("""{"active":true}""", profileType = "UNKNOWN")
      .expectStatus().isNotFound
      .expectBody()
      .jsonPath("userMessage").value<String> { assertThat(it).contains("Profile type not found: UNKNOWN") }
  }

  @Test
  fun `requires the profile types write role`() {
    patchProfileType("""{"active":false}""", roles = listOf("PRISON_API__SPLASH_SCREEN__RW"))
      .expectStatus().isForbidden
    assertThat(profileTypeRepository.findById("PATCH_TEST").orElseThrow().isActive).isTrue()
  }

  @Test
  fun `requires authentication`() {
    webTestClient.patch().uri("/api/profile-types/PATCH_TEST")
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue("""{"active":false}""")
      .exchange()
      .expectStatus().isUnauthorized
  }

  private fun patchProfileType(
    body: String,
    profileType: String = "PATCH_TEST",
    roles: List<String> = listOf("PRISON_API__PROFILE_TYPES_RW"),
  ) = webTestClient.patch().uri("/api/profile-types/{profileType}", profileType)
    .headers(setAuthorisation(roles))
    .contentType(MediaType.APPLICATION_JSON)
    .bodyValue(body)
    .exchange()
}
