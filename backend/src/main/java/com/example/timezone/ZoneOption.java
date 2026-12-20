package com.example.timezone;

/** One entry in a picker: a country (mapped to its main zone) or a raw IANA zone. */
public record ZoneOption(String value, String label, String zoneId, String offset, String group) {}
