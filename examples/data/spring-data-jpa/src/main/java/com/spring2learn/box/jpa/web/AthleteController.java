package com.spring2learn.box.jpa.web;

import com.spring2learn.box.jpa.AthleteRepository;
import com.spring2learn.box.jpa.WodResultRepository;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AthleteController {
    private final AthleteRepository athletes;
    private final WodResultRepository results;

    public AthleteController(AthleteRepository athletes, WodResultRepository results) {
        this.athletes = athletes;
        this.results = results;
    }

    @GetMapping("/api/athletes")
    public List<String> byDivision(@RequestParam(defaultValue = "RX") String division) {
        return athletes.findByDivisionOrderByNameAsc(division).stream().map(a -> a.getName()).toList();
    }

    @GetMapping("/api/podium")
    public List<Map<String, Object>> podium(@RequestParam(defaultValue = "Fran") String wod) {
        return results.findTop3ByWodOrderBySecondsAsc(wod).stream()
            .map(r -> Map.<String, Object>of("seconds", r.getSeconds()))
            .toList();
    }
}
