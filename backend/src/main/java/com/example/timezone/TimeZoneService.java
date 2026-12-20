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

    /** US state -> its main zone. States split across zones use the zone most residents follow. */
    private static final Map<String, String[]> US_STATES = new LinkedHashMap<>();
    static {
        String E = "America/New_York", C = "America/Chicago", M = "America/Denver", P = "America/Los_Angeles";
        Object[][] rows = {
            {"AL", "Alabama", C}, {"AK", "Alaska", "America/Anchorage"}, {"AZ", "Arizona", "America/Phoenix"},
            {"AR", "Arkansas", C}, {"CA", "California", P}, {"CO", "Colorado", M}, {"CT", "Connecticut", E},
            {"DE", "Delaware", E}, {"DC", "District of Columbia", E}, {"FL", "Florida", E}, {"GA", "Georgia", E},
            {"HI", "Hawaii", "Pacific/Honolulu"}, {"ID", "Idaho", "America/Boise"}, {"IL", "Illinois", C},
            {"IN", "Indiana", "America/Indiana/Indianapolis"}, {"IA", "Iowa", C}, {"KS", "Kansas", C},
            {"KY", "Kentucky", E}, {"LA", "Louisiana", C}, {"ME", "Maine", E}, {"MD", "Maryland", E},
            {"MA", "Massachusetts", E}, {"MI", "Michigan", "America/Detroit"}, {"MN", "Minnesota", C},
            {"MS", "Mississippi", C}, {"MO", "Missouri", C}, {"MT", "Montana", M}, {"NE", "Nebraska", C},
            {"NV", "Nevada", P}, {"NH", "New Hampshire", E}, {"NJ", "New Jersey", E}, {"NM", "New Mexico", M},
            {"NY", "New York", E}, {"NC", "North Carolina", E}, {"ND", "North Dakota", C}, {"OH", "Ohio", E},
            {"OK", "Oklahoma", C}, {"OR", "Oregon", P}, {"PA", "Pennsylvania", E}, {"RI", "Rhode Island", E},
            {"SC", "South Carolina", E}, {"SD", "South Dakota", C}, {"TN", "Tennessee", C}, {"TX", "Texas", C},
            {"UT", "Utah", M}, {"VT", "Vermont", E}, {"VA", "Virginia", E}, {"WA", "Washington", P},
            {"WV", "West Virginia", E}, {"WI", "Wisconsin", C}, {"WY", "Wyoming", M},
            {"PR", "Puerto Rico", "America/Puerto_Rico"}, {"GU", "Guam", "Pacific/Guam"},
        };
        for (Object[] r : rows) US_STATES.put((String) r[0], new String[]{(String) r[1], (String) r[2]});
    }

    /** A country's zones from the IANA zone.tab: code -> [zoneId, description]. */
    private static final Map<String, List<String[]>> COUNTRY_ZONE_TABLE = loadZoneTable();

    private static Map<String, List<String[]>> loadZoneTable() {
        Map<String, List<String[]>> table = new TreeMap<>();
        try (var in = TimeZoneService.class.getResourceAsStream("/zone.tab")) {
            String text = new String(Objects.requireNonNull(in, "zone.tab missing").readAllBytes());
            for (String line : text.split("\n")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f = line.split("\t");
                if (!ZoneId.getAvailableZoneIds().contains(f[2])) continue;
                table.computeIfAbsent(f[0], k -> new ArrayList<>())
                        .add(new String[]{f[2], f.length > 3 ? f[3] : ""});
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Could not read zone.tab", e);
        }
        return table;
    }

    private static String countryName(String code) {
        return new Locale("", code).getDisplayCountry(Locale.ENGLISH);
    }

    private static String mainZone(String code) {
        String zone = COUNTRY_ZONES.get(code);
        if (zone != null) return zone;
        List<String[]> zones = COUNTRY_ZONE_TABLE.get(code);
        return zones == null ? null : zones.get(0)[0];
    }

    private static ZoneOption option(String value, String name, String zone, String group, Instant now) {
        String offset = offsetLabel(ZoneId.of(zone), now);
        return new ZoneOption(value, name + " (" + zone + ", " + offset + ")", name, zone, offset, group);
    }

    public List<ZoneOption> listOptions() {
        Instant now = Instant.now();

        // Every country; countries with several zones get one entry per zone.
        List<ZoneOption> countries = new ArrayList<>();
        COUNTRY_ZONE_TABLE.forEach((code, zones) -> {
            String name = countryName(code);
            String main = mainZone(code);
            if (zones.size() == 1) {
                countries.add(option("country:" + code, name, main, "Countries", now));
                return;
            }
            // Main zone first, then east to west, so the common choice is on top.
            List<String[]> ordered = new ArrayList<>(zones);
            ordered.sort(Comparator.<String[]>comparingInt(z -> z[0].equals(main) ? 0 : 1)
                    .thenComparingInt(z -> -ZoneId.of(z[0]).getRules().getOffset(now).getTotalSeconds())
                    .thenComparing(z -> z[1]));
            for (String[] z : ordered) {
                String desc = z[1].isBlank() ? z[0].substring(z[0].lastIndexOf('/') + 1).replace('_', ' ') : z[1];
                String value = z[0].equals(main) ? "country:" + code : "country:" + code + ":" + z[0];
                countries.add(option(value, name + " – " + desc, z[0], "Countries", now));
            }
        });
        countries.sort(Comparator.comparing(o -> o.name().split(" – ")[0])); // stable: keeps zone order

        List<ZoneOption> states = new ArrayList<>();
        US_STATES.forEach((code, s) ->
                states.add(option("state:" + code, s[0] + ", United States", s[1], "US states", now)));

        List<ZoneOption> zones = ZoneId.getAvailableZoneIds().stream()
                .filter(id -> id.contains("/") && !id.startsWith("Etc/") && !id.startsWith("SystemV/"))
                .sorted()
                .map(id -> {
                    String offset = offsetLabel(ZoneId.of(id), now);
                    String name = id.replace('_', ' ');
                    return new ZoneOption(id, name + " (" + offset + ")", name, id, offset, "All time zones");
                })
                .toList();

        List<ZoneOption> all = new ArrayList<>(countries);
        all.addAll(states);
        all.addAll(zones);
        return all;
    }

    /** Accepts a raw IANA zone id, "country:XX", "country:XX:Zone/Id" or "state:XX". */
    public ZoneId resolve(String value) {
        if (value.startsWith("state:")) {
            String[] s = US_STATES.get(value.substring(6).toUpperCase(Locale.ROOT));
            if (s == null) throw new IllegalArgumentException("Unknown US state: " + value);
            return ZoneId.of(s[1]);
        }
        if (value.startsWith("country:")) {
            String[] parts = value.split(":", 3);
            String code = parts[1].toUpperCase(Locale.ROOT);
            if (parts.length == 3) {
                List<String[]> zones = COUNTRY_ZONE_TABLE.getOrDefault(code, List.of());
                if (zones.stream().noneMatch(z -> z[0].equals(parts[2])))
                    throw new IllegalArgumentException("Unknown zone for " + code + ": " + parts[2]);
                return ZoneId.of(parts[2]);
            }
            String zone = mainZone(code);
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
