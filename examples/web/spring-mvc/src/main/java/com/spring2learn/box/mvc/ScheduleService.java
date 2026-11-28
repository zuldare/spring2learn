package com.spring2learn.box.mvc;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ScheduleService {
    private final List<WodClass> classes = List.of(
        new WodClass(1, "mon", "07:00", "Fran", "Marta"),
        new WodClass(2, "mon", "19:00", "Murph", "Leo"),
        new WodClass(3, "tue", "07:00", "Grace", "Marta"));

    public List<WodClass> on(String day) {
        return classes.stream().filter(c -> c.day().equals(day)).toList();
    }

    public Optional<WodClass> byId(long id) {
        return classes.stream().filter(c -> c.id() == id).findFirst();
    }
}
