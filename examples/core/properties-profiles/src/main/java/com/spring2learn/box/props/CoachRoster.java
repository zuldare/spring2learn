package com.spring2learn.box.props;

import java.util.List;
import org.springframework.stereotype.Component;

@Component("coachRoster")
public class CoachRoster {
    private final List<String> coaches = List.of("Marta", "Leo", "Iván");

    public int size() {
        return coaches.size();
    }
}
