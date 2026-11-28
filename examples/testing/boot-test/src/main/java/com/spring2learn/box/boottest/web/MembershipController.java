package com.spring2learn.box.boottest.web;

import com.spring2learn.box.boottest.Membership;
import com.spring2learn.box.boottest.MembershipService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/memberships")
public class MembershipController {
    private final MembershipService memberships;

    public MembershipController(MembershipService memberships) {
        this.memberships = memberships;
    }

    @GetMapping("/{athlete}")
    public ResponseEntity<Membership> find(@PathVariable String athlete) {
        return ResponseEntity.of(memberships.find(athlete)); // 200 or 404
    }

    @PostMapping("/{athlete}/renew")
    public Membership renew(@PathVariable String athlete) {
        return memberships.renew(athlete);
    }
}
