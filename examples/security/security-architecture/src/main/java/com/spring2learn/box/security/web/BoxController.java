package com.spring2learn.box.security.web;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BoxController {

    @GetMapping("/api/public/timetable")
    public List<String> timetable() {
        return List.of("07:00 Fran", "19:00 Murph");
    }

    // @step:context
    @GetMapping("/api/me")
    public Map<String, Object> me(Authentication authentication,                  // injected by Spring MVC
                                  @AuthenticationPrincipal UserDetails user) {    // the principal itself
        Authentication same = SecurityContextHolder.getContext().getAuthentication(); // thread-bound
        return Map.of(
            "name", authentication.getName(),
            "sameObject", same == authentication,
            "username", user.getUsername(),
            "authorities", authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
    }
    // @end
}
