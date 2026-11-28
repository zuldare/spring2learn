package com.spring2learn.box.autoconfig.scoreboard;

import java.util.List;

/** The "library" part: imagine it shipped in its own jar, a box-scoreboard-spring-boot-starter. */
public interface Scoreboard {
    String title();

    void post(String athlete, String result);

    List<String> lines();
}
