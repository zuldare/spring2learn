package com.spring2learn.box.props.before;

import java.util.List;

// @step:hardcoded
/** Before: every value is baked into the code. Changing the capacity means a new build. */
public class HardcodedSettings {
    public String name() {
        return "CrossFit Norte";
    }

    public int capacity() {
        return 12;                // same in dev, in tests and in production
    }

    public List<String> plans() {
        return List.of("monthly", "ten-pack", "drop-in");
    }
}
// @end
