package com.spring2learn.box.aop;

import static org.assertj.core.api.Assertions.assertThat;

import com.spring2learn.box.aop.service.MembershipService;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BootProxyTest {
    @Autowired
    MembershipService memberships; // works in Boot: spring.aop.proxy-target-class=true by default

    @Test
    void springBootPrefersCglibEvenWithAnInterface() {
        assertThat(AopUtils.isCglibProxy(memberships)).isTrue();
    }
}
