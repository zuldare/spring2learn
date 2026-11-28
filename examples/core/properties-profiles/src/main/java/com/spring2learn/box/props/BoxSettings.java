package com.spring2learn.box.props;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class BoxSettings {
    private final String name;
    private final int capacity;
    private final List<String> plans;
    private final int waitlist;
    private final int classesPerDay;
    private final String timezone;

    // @step:value
    public BoxSettings(@Value("${box.name}") String name,                // ${…}: a property placeholder
                       @Value("${box.capacity:10}") int capacity,       // ":10" is the default if missing
                       @Value("#{'${box.plans}'.split(',')}") List<String> plans, // split "a,b,c" with SpEL
                       @Value("#{${box.capacity} * 2}") int waitlist,             // #{…}: SpEL, placeholder inside
                       @Value("#{coachRoster.size() * 6}") int classesPerDay,      // a bean, by name
                       @Value("#{systemProperties['box.tz'] ?: 'Europe/Madrid'}") String timezone) { // Elvis
    // @end
        this.name = name;
        this.capacity = capacity;
        this.plans = plans;
        this.waitlist = waitlist;
        this.classesPerDay = classesPerDay;
        this.timezone = timezone;
    }

    public String name() { return name; }
    public int capacity() { return capacity; }
    public List<String> plans() { return plans; }
    public int waitlist() { return waitlist; }
    public int classesPerDay() { return classesPerDay; }
    public String timezone() { return timezone; }
}
