package com.bmsce.restaurantreservation.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Profiles;
import org.springframework.mock.env.MockEnvironment;

class DevelopmentDataSeederConditionTests {

    @Test
    void requiresBothDevAndExplicitTrue() {
        assertThat(registered(null)).isFalse();
        assertThat(registered("true")).isFalse();
        assertThat(registered(null, "dev")).isFalse();
        assertThat(registered("false", "dev")).isFalse();
        assertThat(registered("yes", "dev")).isFalse();
        assertThat(registered("true", "dev")).isTrue();
    }

    @Test
    void excludesDemoAndProdEvenAlongsideDev() {
        // Evaluate the actual profile expression without starting either environment.
        Profiles condition = Profiles.of(DevelopmentDataSeeder.class.getAnnotation(Profile.class).value());
        for (String excluded : Set.of("demo", "prod")) {
            assertThat(condition.matches(excluded::equals)).isFalse();
            assertThat(condition.matches(Set.of("dev", excluded)::contains)).isFalse();
        }
    }

    private boolean registered(String enabled, String... profiles) {
        try (var context = new AnnotationConfigApplicationContext()) {
            var environment = new MockEnvironment();
            environment.setActiveProfiles(profiles);
            if (enabled != null) {
                environment.setProperty("app.seed.enabled", enabled);
            }
            context.setEnvironment(environment);
            context.register(DevelopmentDataSeeder.class);
            return context.containsBeanDefinition("developmentDataSeeder");
        }
    }
}
