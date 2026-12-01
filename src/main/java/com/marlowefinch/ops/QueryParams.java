package com.marlowefinch.ops;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The one place the query endpoints check their request parameters (TODO-232).
 *
 * A controller makes one instance per request, reads each parameter through it and then
 * calls {@link #validate()}, so every problem in the request is reported together as a
 * 400 by {@link ApiExceptionHandler}. A missing or blank parameter takes its default.
 */
final class QueryParams {

    /**
     * Both ends of a range are included, so "at most 366 days" means at most 366 calendar
     * days: {@code ChronoUnit.DAYS.between(from, to) <= 365}.
     */
    static final int MAX_RANGE_DAYS = 366;
    static final int MIN_LIMIT = 1;
    static final int MAX_LIMIT = 500;

    private static final Pattern ISO_DATE = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    /** Plain ASCII digits only: no sign, no leading zeros, no other Unicode digits. */
    private static final Pattern PLAIN_INTEGER = Pattern.compile("[1-9][0-9]{0,2}");

    private final Clock clock;
    private final List<String> errors = new ArrayList<>();

    QueryParams(Clock clock) {
        this.clock = clock;
    }

    /** {@code from}/{@code to} as a range; missing ends default to the last 30 days ending today. */
    DateRange dateRange(String from, String to) {
        LocalDate today = LocalDate.now(clock);
        LocalDate start = isMissing(from) ? today.minusDays(DateRange.DEFAULT_DAYS) : parseDate("from", from);
        LocalDate end = isMissing(to) ? today : parseDate("to", to);
        if (start != null && end != null) {
            if (start.isAfter(end)) {
                errors.add("from must be on or before to");
            } else if (ChronoUnit.DAYS.between(start, end) + 1 > MAX_RANGE_DAYS) {
                errors.add("the range from..to may span at most " + MAX_RANGE_DAYS + " days");
            }
        }
        return new DateRange(start, end);
    }

    /** {@code limit} as an integer in 1..500, or {@code defaultLimit} when missing. */
    int limit(String limit, int defaultLimit) {
        if (isMissing(limit)) {
            return defaultLimit;
        }
        String trimmed = limit.trim();
        if (PLAIN_INTEGER.matcher(trimmed).matches()) {
            int value = Integer.parseInt(trimmed);
            if (value <= MAX_LIMIT) {
                return value;
            }
        }
        errors.add("limit must be an integer between " + MIN_LIMIT + " and " + MAX_LIMIT);
        return defaultLimit;
    }

    /** Throws {@link InvalidRequestException} with every problem found so far, if any. */
    void validate() {
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(errors);
        }
    }

    private LocalDate parseDate(String name, String value) {
        String trimmed = value.trim();
        if (ISO_DATE.matcher(trimmed).matches()) {
            try {
                return LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (DateTimeParseException e) {
                // well-formed but not a real date, e.g. 2026-02-30
            }
        }
        errors.add(name + " must be an ISO date (YYYY-MM-DD)");
        return null;
    }

    private static boolean isMissing(String value) {
        return value == null || value.isBlank();
    }
}
