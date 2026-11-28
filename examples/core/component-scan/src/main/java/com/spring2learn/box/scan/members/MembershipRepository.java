package com.spring2learn.box.scan.members;

import java.util.Set;
import org.springframework.stereotype.Repository;

// @step:stereotype
@Repository // a @Component for the data layer: also enables exception translation
public class MembershipRepository {
    private final Set<String> active = Set.of("Ana", "Leo", "Marta");

    public boolean isActive(String athlete) {
        return active.contains(athlete);
    }
}
// @end
