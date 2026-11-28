package com.spring2learn.box.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.FilterChainProxy;

@SpringBootTest
class ArchitectureTest {
    @Autowired FilterChainProxy springSecurityFilterChain;
    @Autowired AuthenticationConfiguration authConfig;
    @Autowired PasswordEncoder encoder;

    // @step:filters
    @Test
    void oneFilterChainProxyHoldsTheSecurityFilters() {
        var chain = springSecurityFilterChain.getFilterChains().getFirst();
        assertThat(chain.getFilters()).extracting(f -> f.getClass().getSimpleName())
            .contains("SecurityContextHolderFilter", "BasicAuthenticationFilter",
                      "ExceptionTranslationFilter", "AuthorizationFilter");  // in this order, among others
    }
    // @end

    // @step:manager
    @Test
    void theAuthenticationManagerDelegatesToAProvider() throws Exception {
        AuthenticationManager manager = authConfig.getAuthenticationManager();
        assertThat(manager).isInstanceOf(ProviderManager.class);
        assertThat(((ProviderManager) manager).getProviders()).hasAtLeastOneElementOfType(DaoAuthenticationProvider.class);

        Authentication ok = manager.authenticate(new UsernamePasswordAuthenticationToken("ana", "fran321"));
        assertThat(ok.isAuthenticated()).isTrue();
        assertThat(ok.getCredentials()).isNull();                          // erased after authentication
        assertThatThrownBy(() -> manager.authenticate(new UsernamePasswordAuthenticationToken("ana", "nope")))
            .isInstanceOf(BadCredentialsException.class);
    }
    // @end

    // @step:encoder-test
    @Test
    void passwordsAreStoredAsSaltedHashes() {
        String hash = encoder.encode("wod123");

        assertThat(hash).startsWith("{bcrypt}$2");                         // algorithm id + BCrypt hash
        assertThat(encoder.matches("wod123", hash)).isTrue();
        assertThat(encoder.encode("wod123")).isNotEqualTo(hash);           // random salt every time
    }
    // @end

    @Test
    void theFilterChainIsAServletFilter() {
        assertThat(springSecurityFilterChain).isInstanceOf(Filter.class);
    }
}
