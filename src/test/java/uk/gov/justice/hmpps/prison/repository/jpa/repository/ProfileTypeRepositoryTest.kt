package uk.gov.justice.hmpps.prison.repository.jpa.repository

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import uk.gov.justice.hmpps.kotlin.auth.HmppsAuthenticationHolder
import uk.gov.justice.hmpps.prison.web.config.AuditorAwareImpl

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(HmppsAuthenticationHolder::class, AuditorAwareImpl::class)
class ProfileTypeRepositoryTest {
  @Autowired
  private lateinit var repository: ProfileTypeRepository

  @Autowired
  private lateinit var entityManager: TestEntityManager

  @Test
  fun `findByType returns the profile type`() {
    val profileType = repository.findByType("BUILD").orElseThrow()

    assertThat(profileType.type).isEqualTo("BUILD")
    assertThat(profileType.category).isEqualTo("PA")
    assertThat(profileType.description).isEqualTo("Build")
  }

  @Test
  fun `findByType returns inactive profile types`() {
    assertThat(repository.findByType("TREAT").orElseThrow().isActive).isFalse()
  }

  @Test
  fun `findByType returns empty for an unknown profile type`() {
    assertThat(repository.findByType("UNKNOWN")).isEmpty()
  }

  @Test
  fun `persists a change to the active flag`() {
    repository.findByType("BUILD").orElseThrow().isActive = false
    entityManager.flush()
    entityManager.clear()

    assertThat(repository.findByTypeAndCategoryAndActive("BUILD", "PA", true)).isEmpty()
    assertThat(repository.findByType("BUILD").orElseThrow().isActive).isFalse()
  }
}
