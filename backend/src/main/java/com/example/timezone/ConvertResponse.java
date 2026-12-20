package com.example.timezone;

/** instant is the converted moment in UTC (ISO-8601), used to schedule tasks. */
public record ConvertResponse(ZonedTime from, ZonedTime to, String difference, String instant) {

    public record ZonedTime(String zoneId, String dateTime, String date, String time,
                            String offset, String abbreviation) {}
}
