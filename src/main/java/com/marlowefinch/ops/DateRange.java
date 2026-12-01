package com.marlowefinch.ops;

import java.time.LocalDate;

/**
 * A closed date range for the query endpoints; both ends are included.
 *
 * Request parameters are turned into a range (defaults, parsing and the range checks)
 * by {@link QueryParams}, never here.
 */
public record DateRange(LocalDate from, LocalDate to) {

    public static final int DEFAULT_DAYS = 30;
}
