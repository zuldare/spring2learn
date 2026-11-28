package com.spring2learn.box.actuator;

import java.util.Map;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.stereotype.Component;

// @step:endpoint
@Component
@Endpoint(id = "boxstatus")                  // /actuator/boxstatus (once exposed) and JMX
public class BoxStatusEndpoint {
    private final Equipment equipment;

    public BoxStatusEndpoint(Equipment equipment) {
        this.equipment = equipment;
    }

    @ReadOperation                           // HTTP GET
    public Map<String, Integer> status() {
        return Map.of("workingRowers", equipment.workingRowers());
    }

    @WriteOperation                          // HTTP POST, JSON body {"rowers": 4}
    public void rowers(int rowers) {
        equipment.setWorkingRowers(rowers);
    }
}
// @end
