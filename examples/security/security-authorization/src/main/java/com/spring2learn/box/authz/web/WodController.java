package com.spring2learn.box.authz.web;

import com.spring2learn.box.authz.Result;
import com.spring2learn.box.authz.ResultService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WodController {
    private final ResultService results;

    public WodController(ResultService results) {
        this.results = results;
    }

    @GetMapping("/api/public/wods/today")
    public String today() {
        return "Fran";
    }

    @GetMapping("/api/wods")
    public List<String> wods() {
        return List.of("Fran", "Murph", "Grace");
    }

    @PostMapping("/api/wods")
    public Map<String, String> publish(@RequestParam String name) {
        return Map.of("published", name);
    }

    @DeleteMapping("/api/wods/{name}")
    public Map<String, String> delete(@PathVariable String name) {
        return Map.of("deleted", name);
    }

    @GetMapping("/api/admin/stats")
    public Map<String, Integer> stats() {
        return Map.of("results", results.countAll());
    }

    @GetMapping("/api/athletes/{name}/history")
    public String history(@PathVariable String name) {
        return results.history(name);
    }

    @GetMapping("/api/results/{id}")
    public Result result(@PathVariable long id) {
        return results.result(id);
    }
}
