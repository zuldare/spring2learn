package com.spring2learn.box.authz;

import jakarta.annotation.security.RolesAllowed;
import java.util.Map;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class ResultService {
    private final Map<Long, Result> results = Map.of(
        1L, new Result(1, "ana", "Fran", 231),
        2L, new Result(2, "leo", "Fran", 262));

    // @step:pre-authorize
    @PreAuthorize("hasRole('COACH') or #athlete == authentication.name") // SpEL with the argument
    public String history(String athlete) {
        return athlete + ": Fran 3:51, Murph 45:10";
    }
    // @end

    // @step:post-authorize
    @PostAuthorize("returnObject.athlete() == authentication.name or hasRole('COACH')") // checks the RESULT
    public Result result(long id) {
        return results.get(id);
    }

    @Secured("ROLE_COACH")          // older Spring annotation: full authority name, no SpEL
    public int countAll() {
        return results.size();
    }

    @RolesAllowed("ADMIN")          // JSR-250: role name, ROLE_ prefix added for you
    public String purge() {
        return "purged";
    }
    // @end
}
