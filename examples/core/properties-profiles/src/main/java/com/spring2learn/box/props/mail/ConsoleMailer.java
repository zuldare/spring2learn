package com.spring2learn.box.props.mail;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// @step:profiles
@Component
@Profile({"dev", "default"}) // active in dev, and when no profile is active at all
public class ConsoleMailer implements Mailer {
    @Override
    public String send(String to, String text) {
        return "console → " + to + ": " + text;
    }
}
// @end
