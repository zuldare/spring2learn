package com.spring2learn.box.boottest.before;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spring2learn.box.boottest.MembershipService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// @step:everything
/** Before: the whole application, the real bank gateway included, to check one controller rule. */
@SpringBootTest
class EverythingTest {
    @Autowired
    MembershipService memberships;

    @Test
    void theRealGatewayMakesTheTestUseless() {
        assertThatThrownBy(() -> memberships.renew("Ana"))
            .isInstanceOf(IllegalStateException.class);   // "the bank is not reachable from here"
    }
}
// @end
