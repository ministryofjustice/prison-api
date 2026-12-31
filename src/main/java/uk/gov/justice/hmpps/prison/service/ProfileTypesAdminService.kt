package uk.gov.justice.hmpps.prison.service

import jakarta.transaction.Transactional
import org.springframework.stereotype.Service
import uk.gov.justice.hmpps.prison.repository.jpa.repository.ProfileTypeRepository

@Service
@Transactional
class ProfileTypesAdminService(private val profileTypeRepository: ProfileTypeRepository) {
  fun updateActive(profileType: String, active: Boolean) {
    val type = profileTypeRepository.findByType(profileType)
      .orElseThrow { EntityNotFoundException("Profile type not found: $profileType") }
    type.isActive = active
  }
}
