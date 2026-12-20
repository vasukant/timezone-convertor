package com.example.timezone;

/** One entry in a picker: a country zone, a US state or a raw IANA zone. name is the short display text. */
public record ZoneOption(String value, String label, String name, String zoneId, String offset, String group) {}
