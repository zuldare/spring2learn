package com.spring2learn.box.jpa;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AthleteService {
    private final AthleteRepository athletes;

    public AthleteService(AthleteRepository athletes) {
        this.athletes = athletes;
    }

    // @step:dirty-checking
    @Transactional
    public void rename(long id, String newName) {
        Athlete athlete = athletes.findById(id).orElseThrow(); // managed by the persistence context
        athlete.setName(newName);                              // no save(): the change is flushed at commit
    }
    // @end

    @Transactional
    public int promoteScaled() {
        return athletes.moveAll("SCALED", "RX");
    }
}
