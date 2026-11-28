package com.spring2learn.box.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WodResultRepository extends JpaRepository<WodResult, Long> {
    List<WodResult> findTop3ByWodOrderBySecondsAsc(String wod);
}
