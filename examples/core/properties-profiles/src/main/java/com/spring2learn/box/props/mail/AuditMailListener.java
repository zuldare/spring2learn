package com.spring2learn.box.props.mail;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Profile expressions: everywhere except in production. */
@Component
@Profile("!prod")
public class AuditMailListener {
}
