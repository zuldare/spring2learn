package com.spring2learn.box.authz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
class MethodSecurityTest {
    @Autowired
    ResultService results;   // a proxy: the checks run around each method call

    // @step:method-test
    @Test
    @WithMockUser(username = "ana", roles = "ATHLETE")
    void anAthleteSeesOnlyHerOwnData() {
        assertThat(results.history("ana")).startsWith("ana:");          // #athlete == authentication.name
        assertThatThrownBy(() -> results.history("leo"))
            .isInstanceOf(AccessDeniedException.class);                 // → 403 through the web layer
        assertThat(results.result(1).athlete()).isEqualTo("ana");       // @PostAuthorize on the return value
        assertThatThrownBy(() -> results.result(2)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> results.countAll()).isInstanceOf(AccessDeniedException.class); // @Secured
    }
    // @end

    @Test
    @WithMockUser(username = "marta", roles = "COACH")
    void aCoachSeesEverybody() {
        assertThat(results.history("leo")).startsWith("leo:");
        assertThat(results.result(2).athlete()).isEqualTo("leo");
        assertThat(results.countAll()).isEqualTo(2);
        assertThatThrownBy(() -> results.purge()).isInstanceOf(AccessDeniedException.class); // @RolesAllowed("ADMIN")
    }

    @Test
    void withoutAuthenticationMethodSecurityRefusesToRun() {
        assertThatThrownBy(() -> results.history("ana"))
            .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }
}
