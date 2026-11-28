package com.spring2learn.box.authz;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true) // @PreAuthorize on by default; + @Secured, @RolesAllowed
public class SecurityConfig {

    // @step:url-rules
    @Bean
    public SecurityFilterChain api(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth                       // evaluated top-down: first match wins
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/api/wods/**").hasRole("ADMIN")   // specific first…
                .requestMatchers(HttpMethod.POST, "/api/wods/**").hasRole("COACH")
                .requestMatchers("/api/admin/**").hasAuthority("ROLE_ADMIN")          // same as hasRole("ADMIN")
                .anyRequest().authenticated())                                         // …general last
            .httpBasic(withDefaults());                               // CSRF stays ON (the default)
        return http.build();
    }
    // @end

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public UserDetailsService users(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
            User.withUsername("ana").password(encoder.encode("fran321")).roles("ATHLETE").build(),
            User.withUsername("marta").password(encoder.encode("wod123")).roles("COACH").build(),
            User.withUsername("root").password(encoder.encode("admin1")).roles("ADMIN", "COACH").build());
    }
}
