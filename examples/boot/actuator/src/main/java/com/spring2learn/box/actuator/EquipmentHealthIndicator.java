package com.spring2learn.box.actuator;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

// @step:health
@Component                      // bean name "equipmentHealthIndicator" → component "equipment"
public class EquipmentHealthIndicator implements HealthIndicator {
    private final Equipment equipment;

    public EquipmentHealthIndicator(Equipment equipment) {
        this.equipment = equipment;
    }

    @Override
    public Health health() {
        int rowers = equipment.workingRowers();
        Health.Builder status = rowers >= 2 ? Health.up() : Health.down(); // DOWN → HTTP 503
        return status.withDetail("workingRowers", rowers).build();
    }
}
// @end
