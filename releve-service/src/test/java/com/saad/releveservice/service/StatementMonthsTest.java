package com.saad.releveservice.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StatementMonthsTest {

    @Test
    void usesCasablancaMonthBoundariesStartInclusiveEndExclusive() {
        YearMonth november = YearMonth.of(2026, 11);

        assertEquals(Instant.parse("2026-10-31T23:00:00Z"), StatementMonths.start(november));
        assertEquals(Instant.parse("2026-11-30T23:00:00Z"), StatementMonths.end(november));
        assertEquals(YearMonth.of(2026, 11), StatementMonths.parse("2026-11"));
        assertEquals("2026-11", StatementMonths.format(november));
    }

    @Test
    void rejectsInvalidMonthFormats() {
        for (String invalid : List.of("2026-13", "2026-1", "2026-11-01", "2026/11", "nov-2026", "")) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                    () -> StatementMonths.parse(invalid));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }
        assertThrows(ResponseStatusException.class, () -> StatementMonths.parse(null));
    }

    @Test
    void rejectsCurrentAndFutureMonthsInCasablanca() {
        // 2027-01-31T23:30Z is already 2027-02-01 00:30 in Africa/Casablanca.
        Clock clock = Clock.fixed(Instant.parse("2027-01-31T23:30:00Z"), ZoneOffset.UTC);

        assertEquals(YearMonth.of(2027, 2), StatementMonths.currentMonth(clock));
        StatementMonths.requirePast(YearMonth.of(2027, 1), clock);
        StatementMonths.requirePast(YearMonth.of(2026, 11), clock);

        for (YearMonth rejected : List.of(YearMonth.of(2027, 2), YearMonth.of(2027, 3))) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                    () -> StatementMonths.requirePast(rejected, clock));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }
    }
}
