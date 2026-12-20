package com.example.timezone;

import org.springframework.stereotype.Service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class TimeZoneService {

    /** ISO country code -> the zone most people in that country use. */
    private static final Map<String, String> COUNTRY_ZONES = Map.ofEntries(
            Map.entry("AE", "Asia/Dubai"), Map.entry("AF", "Asia/Kabul"),
            Map.entry("AR", "America/Argentina/Buenos_Aires"), Map.entry("AT", "Europe/Vienna"),
            Map.entry("AU", "Australia/Sydney"), Map.entry("BD", "Asia/Dhaka"),
            Map.entry("BE", "Europe/Brussels"), Map.entry("BR", "America/Sao_Paulo"),
            Map.entry("BT", "Asia/Thimphu"), Map.entry("CA", "America/Toronto"),
            Map.entry("CH", "Europe/Zurich"), Map.entry("CL", "America/Santiago"),
            Map.entry("CN", "Asia/Shanghai"), Map.entry("CO", "America/Bogota"),
            Map.entry("CZ", "Europe/Prague"), Map.entry("DE", "Europe/Berlin"),
            Map.entry("DK", "Europe/Copenhagen"), Map.entry("EG", "Africa/Cairo"),
            Map.entry("ES", "Europe/Madrid"), Map.entry("ET", "Africa/Addis_Ababa"),
            Map.entry("FI", "Europe/Helsinki"), Map.entry("FR", "Europe/Paris"),
            Map.entry("GB", "Europe/London"), Map.entry("GH", "Africa/Accra"),
            Map.entry("GR", "Europe/Athens"), Map.entry("HK", "Asia/Hong_Kong"),
            Map.entry("HU", "Europe/Budapest"), Map.entry("ID", "Asia/Jakarta"),
            Map.entry("IE", "Europe/Dublin"), Map.entry("IL", "Asia/Jerusalem"),
            Map.entry("IN", "Asia/Kolkata"), Map.entry("IQ", "Asia/Baghdad"),
            Map.entry("IR", "Asia/Tehran"), Map.entry("IS", "Atlantic/Reykjavik"),
            Map.entry("IT", "Europe/Rome"), Map.entry("JP", "Asia/Tokyo"),
            Map.entry("KE", "Africa/Nairobi"), Map.entry("KR", "Asia/Seoul"),
            Map.entry("KW", "Asia/Kuwait"), Map.entry("LK", "Asia/Colombo"),
            Map.entry("MA", "Africa/Casablanca"), Map.entry("MM", "Asia/Yangon"),
            Map.entry("MV", "Indian/Maldives"), Map.entry("MX", "America/Mexico_City"),
            Map.entry("MY", "Asia/Kuala_Lumpur"), Map.entry("NG", "Africa/Lagos"),
            Map.entry("NL", "Europe/Amsterdam"), Map.entry("NO", "Europe/Oslo"),
            Map.entry("NP", "Asia/Kathmandu"), Map.entry("NZ", "Pacific/Auckland"),
            Map.entry("OM", "Asia/Muscat"), Map.entry("PE", "America/Lima"),
            Map.entry("PH", "Asia/Manila"), Map.entry("PK", "Asia/Karachi"),
            Map.entry("PL", "Europe/Warsaw"), Map.entry("PT", "Europe/Lisbon"),
            Map.entry("QA", "Asia/Qatar"), Map.entry("RO", "Europe/Bucharest"),
            Map.entry("RU", "Europe/Moscow"), Map.entry("SA", "Asia/Riyadh"),
            Map.entry("SE", "Europe/Stockholm"), Map.entry("SG", "Asia/Singapore"),
            Map.entry("TH", "Asia/Bangkok"), Map.entry("TR", "Europe/Istanbul"),
            Map.entry("TW", "Asia/Taipei"), Map.entry("UA", "Europe/Kyiv"),
            Map.entry("US", "America/New_York"), Map.entry("VN", "Asia/Ho_Chi_Minh"),
            Map.entry("ZA", "Africa/Johannesburg")
    );

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter ZONE_ABBR = DateTimeFormatter.ofPattern("z", Locale.ENGLISH);

    public List<ZoneOption> listOptions() {
        Instant now = Instant.now();
        List<ZoneOption> countries = new ArrayList<>();
        COUNTRY_ZONES.forEach((code, zone) -> {
            String name = new Locale("", code).getDisplayCountry(Locale.ENGLISH);
            String offset = offsetLabel(ZoneId.of(zone), now);
            countries.add(new ZoneOption("country:" + code, name + " (" + zone + ", " + offset + ")",
                    zone, offset, "Countries"));
        });
        countries.sort(Comparator.comparing(ZoneOption::label));

        List<ZoneOption> zones = ZoneId.getAvailableZoneIds().stream()
                .filter(id -> id.contains("/") && !id.startsWith("Etc/") && !id.startsWith("SystemV/"))
                .sorted()
                .map(id -> {
                    String offset = offsetLabel(ZoneId.of(id), now);
                    return new ZoneOption(id, id.replace('_', ' ') + " (" + offset + ")", id, offset, "All time zones");
                })
                .toList();

        List<ZoneOption> all = new ArrayList<>(countries);
        all.addAll(zones);
        return all;
    }

    /** Accepts either a raw IANA zone id or "country:XX". */
    public ZoneId resolve(String value) {
        if (value.startsWith("country:")) {
            String zone = COUNTRY_ZONES.get(value.substring(8).toUpperCase(Locale.ROOT));
            if (zone == null) throw new IllegalArgumentException("Unknown country: " + value);
            return ZoneId.of(zone);
        }
        try {
            return ZoneId.of(value);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Unknown time zone: " + value);
        }
    }

    public ConvertResponse convert(ConvertRequest req) {
        ZoneId from = resolve(req.fromZone());
        ZoneId to = resolve(req.toZone());
        LocalDateTime local;
        try {
            local = LocalDateTime.parse(req.dateTime());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Date/time must look like 2026-12-20T14:30");
        }
        ZonedDateTime source = local.atZone(from);
        ZonedDateTime target = source.withZoneSameInstant(to);

        int diffSeconds = target.getOffset().getTotalSeconds() - source.getOffset().getTotalSeconds();
        return new ConvertResponse(describe(source), describe(target), differenceLabel(diffSeconds, from, to),
                source.toInstant().toString());
    }

    private ConvertResponse.ZonedTime describe(ZonedDateTime z) {
        return new ConvertResponse.ZonedTime(
                z.getZone().getId(),
                z.toLocalDateTime().toString(),
                z.format(DATE),
                z.format(TIME),
                offsetLabel(z.getOffset()),
                z.format(ZONE_ABBR));
    }

    private static String differenceLabel(int seconds, ZoneId from, ZoneId to) {
        if (seconds == 0) return to.getId() + " is on the same time as " + from.getId();
        int abs = Math.abs(seconds);
        String amount = (abs / 3600) + "h" + (abs % 3600 != 0 ? " " + (abs % 3600) / 60 + "m" : "");
        return to.getId() + " is " + amount + (seconds > 0 ? " ahead of " : " behind ") + from.getId();
    }

    private static String offsetLabel(ZoneId zone, Instant at) {
        return offsetLabel(zone.getRules().getOffset(at));
    }

    private static String offsetLabel(ZoneOffset offset) {
        return "UTC" + (offset.getTotalSeconds() == 0 ? "+00:00" : offset.getId());
    }
}
