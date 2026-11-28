package com.spring2learn.box.bootprops;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

// @step:properties
@ConfigurationProperties(prefix = "box")   // binds box.* onto this record, by name
@Validated                                  // Bean Validation at startup
public record BoxProperties(
    @NotBlank String name,
    @Min(1) @Max(50) int maxAthletes,               // box.max-athletes, box.maxAthletes, BOX_MAXATHLETES…
    @DefaultValue("60m") Duration classDuration,    // "60m" → Duration.ofMinutes(60)
    List<String> plans,                             // YAML list or "a,b,c"
    @Valid Address address) {                       // nested object: box.address.*

    public record Address(String street, @NotBlank String city) {
    }
}
// @end
