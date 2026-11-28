package com.spring2learn.box.bootprops.before;

import org.springframework.beans.factory.annotation.Value;

// @step:value
/** Before: one @Value per setting, the prefix repeated everywhere, and no validation. */
public class ValueBasedSettings {
    @Value("${box.name}") String name;
    @Value("${box.max-athletes}") int maxAthletes;
    @Value("${box.class-duration}") String classDuration;    // a String: convert it yourself
    @Value("${box.address.city}") String city;
    // …one more line, and one more chance of a typo, for every property
}
// @end
