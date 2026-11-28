package com.spring2learn.box.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.List;

// @step:entity
@Entity                                   // a JPA entity: one row of table "athlete"
public class Athlete {
    @Id                                   // primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(nullable = false, length = 10)
    private String division;

    @OneToMany(mappedBy = "athlete")      // the other side owns the foreign key
    private List<WodResult> results = new ArrayList<>();

    protected Athlete() {                 // JPA needs a no-arg constructor
    }
    // @end

    public Athlete(String name, String division) {
        this.name = name;
        this.division = division;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDivision() { return division; }
    public List<WodResult> getResults() { return results; }
}
