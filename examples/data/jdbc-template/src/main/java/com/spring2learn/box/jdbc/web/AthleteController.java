package com.spring2learn.box.jdbc.web;

import com.spring2learn.box.jdbc.Athlete;
import com.spring2learn.box.jdbc.AthleteRepository;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AthleteController {
    private final AthleteRepository athletes;

    public AthleteController(AthleteRepository athletes) {
        this.athletes = athletes;
    }

    @GetMapping("/api/athletes")
    public List<Athlete> byDivision(@RequestParam(defaultValue = "RX") String division) {
        return athletes.findByDivision(division);
    }

    @GetMapping("/api/fran")
    public Map<String, Integer> fran() {
        return athletes.bestTimes("Fran");
    }

    @PostMapping("/api/athletes")
    public Map<String, Long> add(@RequestParam String name, @RequestParam String division) {
        return Map.of("id", athletes.add(name, division));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<Map<String, String>> duplicate(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "athlete already exists"));
    }
}
