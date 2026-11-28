package com.spring2learn.box.security;

import java.util.Map;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// @step:user-details
@Service
public class MemberUserDetailsService implements UserDetailsService { // "how do I find a user by name?"
    private final Map<String, UserDetails> members;

    public MemberUserDetailsService(PasswordEncoder encoder) {
        this.members = Map.of(
            "marta", User.withUsername("marta").password(encoder.encode("wod123")).roles("COACH").build(),
            "ana", User.withUsername("ana").password(encoder.encode("fran321")).roles("ATHLETE").build());
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        UserDetails member = members.get(username);
        if (member == null) {
            throw new UsernameNotFoundException(username); // never return null
        }
        return User.withUserDetails(member).build();    // a copy: the framework erases credentials
    }
}
// @end
