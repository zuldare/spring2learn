package com.spring2learn.box.rest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// @step:dto
public record BookingRequest(
    @NotBlank @Size(max = 80) String athlete,   // Bean Validation constraints,
    @NotBlank String wod) {                     // checked when the parameter has @Valid
}
// @end
