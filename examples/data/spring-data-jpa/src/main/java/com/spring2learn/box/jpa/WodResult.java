package com.spring2learn.box.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class WodResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) // owns the athlete_id foreign key
    private Athlete athlete;

    private String wod;
    private int seconds;

    protected WodResult() {
    }

    public Athlete getAthlete() { return athlete; }
    public String getWod() { return wod; }
    public int getSeconds() { return seconds; }
}
