package com.spring2learn.box.actuator;

import java.util.Map;
import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.stereotype.Component;

// @step:info
@Component
public class BoxInfoContributor implements InfoContributor {
    @Override
    public void contribute(Info.Builder builder) {
        builder.withDetail("box", Map.of("name", "CrossFit Norte", "openFrom", "06:00"));
    }
}
// @end
