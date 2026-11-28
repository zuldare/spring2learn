package com.spring2learn.box.mvc.web;

import com.spring2learn.box.mvc.ScheduleService;
import com.spring2learn.box.mvc.WodClass;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

// @step:controller
@Controller                        // a web controller whose methods return VIEW names by default
@RequestMapping("/schedule")       // prefix for every method below
public class ScheduleController {
    private final ScheduleService schedule;

    public ScheduleController(ScheduleService schedule) {
        this.schedule = schedule;
    }

    @GetMapping                    // GET /schedule
    public String day(@RequestParam(defaultValue = "mon") String day, Model model) {
        model.addAttribute("day", day);                     // data for the view
        model.addAttribute("classes", schedule.on(day));
        return "schedule";                                  // logical view name → templates/schedule.html
    }
    // @end

    // @step:params
    @GetMapping("/classes/{id}")   // GET /schedule/classes/2
    @ResponseBody                  // write the return value to the body (JSON), no view
    public WodClass byId(@PathVariable long id,                                   // "2" → long
                         @RequestParam(required = false) String coach,            // ?coach=… optional
                         @RequestHeader(value = "X-Box", defaultValue = "Norte") String box) {
        WodClass found = schedule.byId(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "no class " + id));
        if (coach != null && !coach.equals(found.coach())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, coach + " doesn't coach class " + id);
        }
        return found;
    }

    @GetMapping("/week")
    public String week(@RequestParam int weekNumber) {   // required by default: missing → 400
        return "redirect:/schedule?day=mon";             // a redirect, not a view
    }
    // @end
}
