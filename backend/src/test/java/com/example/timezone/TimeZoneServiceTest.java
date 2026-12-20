package com.example.timezone;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TimeZoneServiceTest {

    private final TimeZoneService service = new TimeZoneService();

    @Test
    void convertsIndiaToNewYorkInWinter() {
        ConvertResponse r = service.convert(new ConvertRequest("country:IN", "America/New_York", "2026-12-20T20:00"));
        assertEquals("2026-12-20T09:30", r.to().dateTime());
        assertEquals("UTC-05:00", r.to().offset());
        assertTrue(r.difference().contains("10h 30m behind"));
        assertEquals("2026-12-20T14:30:00Z", r.instant());
    }

    @Test
    void handlesDaylightSavingAndDateChange() {
        ConvertResponse r = service.convert(new ConvertRequest("Europe/London", "Asia/Tokyo", "2026-07-01T18:00"));
        assertEquals("2026-07-02T02:00", r.to().dateTime());
    }

    @Test
    void rejectsUnknownZone() {
        assertThrows(IllegalArgumentException.class,
                () -> service.convert(new ConvertRequest("Mars/Base", "UTC", "2026-01-01T00:00")));
    }

    @Test
    void listsCountriesAndZones() {
        var options = service.listOptions();
        assertTrue(options.stream().anyMatch(o -> o.value().equals("country:IN")));
        assertTrue(options.stream().anyMatch(o -> o.value().equals("Asia/Kolkata")));
    }

    @Test
    void resolvesUsStates() {
        assertEquals("America/Chicago", service.resolve("state:TX").getId());
        assertEquals("America/Los_Angeles", service.resolve("state:CA").getId());
        assertEquals("Pacific/Honolulu", service.resolve("state:HI").getId());
        ConvertResponse r = service.convert(new ConvertRequest("state:NY", "state:CA", "2026-12-20T12:00"));
        assertEquals("2026-12-20T09:00", r.to().dateTime());
    }

    @Test
    void listsEveryZoneOfMultiZoneCountries() {
        var options = service.listOptions();
        long us = options.stream().filter(o -> o.value().startsWith("country:US")).count();
        long au = options.stream().filter(o -> o.value().startsWith("country:AU")).count();
        assertTrue(us > 20, "US zones: " + us);
        assertTrue(au > 5, "AU zones: " + au);
        assertEquals(51 + 2, options.stream().filter(o -> o.group().equals("US states")).count());
        assertEquals("Australia/Perth", service.resolve("country:AU:Australia/Perth").getId());
        assertEquals("Australia/Sydney", service.resolve("country:AU").getId());
        assertThrows(IllegalArgumentException.class, () -> service.resolve("country:IN:Europe/Paris"));
        // values must be unique for the pickers
        assertEquals(options.size(), options.stream().map(ZoneOption::value).distinct().count());
    }
}
