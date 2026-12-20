package com.example.timezone;

import jakarta.validation.constraints.NotBlank;

/** dateTime is a local date-time in the source zone, e.g. 2026-12-20T14:30 */
public record ConvertRequest(@NotBlank String fromZone, @NotBlank String toZone, @NotBlank String dateTime) {}
