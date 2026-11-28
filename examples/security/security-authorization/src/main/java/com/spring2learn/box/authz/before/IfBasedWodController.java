package com.spring2learn.box.authz.before;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

// @step:if-based
/** Before: permission checks scattered as ifs inside each handler. */
public class IfBasedWodController {
    public ResponseEntity<String> publish(HttpServletRequest request, String wod) {
        if (!request.isUserInRole("COACH")) {                 // copied into every write method…
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok("published " + wod);
    }

    public ResponseEntity<String> delete(HttpServletRequest request, String wod) {
        if (!request.isUserInRole("COACH")) {                 // …forgotten here: should be ADMIN!
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok("deleted " + wod);
    }
}
// @end
