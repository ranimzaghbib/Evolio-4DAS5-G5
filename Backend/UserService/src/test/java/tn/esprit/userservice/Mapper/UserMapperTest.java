package tn.esprit.userservice.Mapper;

import org.junit.jupiter.api.Test;

import tn.esprit.userservice.Entities.UserPreference;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserMapperTest {

    /** The entity's collection is lazy: returning it as is fails once the session is closed. */
    @Test
    void preferenceDtoDoesNotExposeTheEntityCollection() {
        UserPreference preference = new UserPreference();
        preference.setCategoriesPreferees(Set.of("Java", "Design"));

        var categories = UserMapper.toPreferenceDTO(preference).categoriesPreferees();

        assertThat(categories)
                .containsExactlyInAnyOrder("Java", "Design")
                .isNotSameAs(preference.getCategoriesPreferees());
    }
}
