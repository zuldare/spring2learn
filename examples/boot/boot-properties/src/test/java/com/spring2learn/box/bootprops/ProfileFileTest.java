package com.spring2learn.box.bootprops;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// @step:profile-file
@SpringBootTest
@ActiveProfiles("prod")                 // loads application-prod.yml on top of application.yml
class ProfileFileTest {
    @Autowired
    BoxProperties box;

    @Test
    void theProfileSpecificFileWins() {
        assertThat(box.maxAthletes()).isEqualTo(20);       // from application-prod.yml
        assertThat(box.name()).isEqualTo("CrossFit Norte"); // still from application.yml
    }
}
// @end
