package com.spring2learn.box.security.before;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

// @step:manual
/** Before: every endpoint decodes the Authorization header and checks the password itself. */
public class ManualAuthController {
    public ResponseEntity<String> schedule(String authorization) {
        if (authorization == null || !authorization.startsWith("Basic ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String[] userAndPassword = new String(Base64.getDecoder().decode(authorization.substring(6)),
            StandardCharsets.UTF_8).split(":", 2);
        if (!userAndPassword[0].equals("marta") || !userAndPassword[1].equals("wod123")) { // plain text!
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok("Monday: Fran");
    }
}
// @end
