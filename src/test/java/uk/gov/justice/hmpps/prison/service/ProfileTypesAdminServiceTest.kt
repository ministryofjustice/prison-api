package uk.gov.justice.hmpps.prison.service

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import uk.gov.justice.hmpps.prison.repository.jpa.model.ProfileType
import uk.gov.justice.hmpps.prison.repository.jpa.repository.ProfileTypeRepository
import java.util.Optional

class ProfileTypesAdminServiceTest {
  private val profileTypeRepository: ProfileTypeRepository = mock()
  private val service = ProfileTypesAdminService(profileTypeRepository)

  @ParameterizedTest
  @ValueSource(booleans = [true, false])
  fun `sets the requested active flag`(active: Boolean) {
    val profileType = ProfileType.builder().type("SMOKE").active(!active).build()
    whenever(profileTypeRepository.findByType("SMOKE")).thenReturn(Optional.of(profileType))

    service.updateActive("SMOKE", active)

    assertThat(profileType.isActive).isEqualTo(active)
  }

  @Test
  fun `throws when the profile type does not exist`() {
    whenever(profileTypeRepository.findByType("UNKNOWN")).thenReturn(Optional.empty())

    assertThatThrownBy { service.updateActive("UNKNOWN", true) }
      .isInstanceOf(EntityNotFoundException::class.java)
      .hasMessage("Profile type not found: UNKNOWN")
  }
}
