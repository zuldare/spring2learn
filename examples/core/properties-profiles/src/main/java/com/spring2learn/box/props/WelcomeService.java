package com.spring2learn.box.props;

import com.spring2learn.box.props.mail.Mailer;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
public class WelcomeService {
    private final Environment env;
    private final Mailer mailer;

    public WelcomeService(Environment env, Mailer mailer) {
        this.env = env;
        this.mailer = mailer;
    }

    public String welcome(String athlete) {
        String box = env.getProperty("box.name", "the box");  // the Environment API, with a default
        return mailer.send(athlete, "Welcome to " + box);
    }
}
