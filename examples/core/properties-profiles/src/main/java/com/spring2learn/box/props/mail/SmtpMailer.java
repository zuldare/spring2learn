package com.spring2learn.box.props.mail;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public class SmtpMailer implements Mailer {
    @Override
    public String send(String to, String text) {
        return "smtp → " + to + ": " + text;
    }
}
