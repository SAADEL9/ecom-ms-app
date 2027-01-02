package com.saad.releveservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class StatementMonths {

    public static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM").withResolverStyle(ResolverStyle.STRICT);

    private StatementMonths() {
    }

    public static YearMonth parse(String value) {
        if (value == null) {
            throw badRequest("month must use yyyy-MM format");
        }
        try {
            return YearMonth.parse(value, MONTH_FORMAT);
        } catch (DateTimeParseException e) {
            throw badRequest("month must use yyyy-MM format");
        }
    }

    public static String format(YearMonth month) {
        return month.format(MONTH_FORMAT);
    }

    public static Instant start(YearMonth month) {
        return month.atDay(1).atStartOfDay(ZONE).toInstant();
    }

    public static Instant end(YearMonth month) {
        return month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
    }

    public static YearMonth currentMonth(Clock clock) {
        return YearMonth.now(clock.withZone(ZONE));
    }

    public static void requirePast(YearMonth month, Clock clock) {
        if (!month.isBefore(currentMonth(clock))) {
            throw badRequest("Statement month must be in the past");
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
