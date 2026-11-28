package com.spring2learn.box.aop.service;

import com.spring2learn.box.aop.Tracked;
import org.springframework.stereotype.Service;

@Service
public class MembershipService implements Renewals {
    @Override
    @Tracked
    public String renew(String athlete) {
        return athlete + " renewed";
    }
}
