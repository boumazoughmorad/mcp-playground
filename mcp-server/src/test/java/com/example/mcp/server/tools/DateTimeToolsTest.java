package com.example.mcp.server.tools;

import com.example.mcp.server.tools.DateTimeTools.DateResult;
import com.example.mcp.server.tools.DateTimeTools.DaysBetweenResult;
import com.example.mcp.server.tools.DateTimeTools.TimeResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DateTimeToolsTest {

    private final DateTimeTools dateTimeTools = new DateTimeTools();

    @Test
    void shouldReturnCurrentDateAndTime() {
        DateResult date = dateTimeTools.getCurrentDate();
        assertNotNull(date.date());
        assertDoesNotThrow(() -> LocalDate.parse(date.date()));

        TimeResult time = dateTimeTools.getCurrentTime();
        assertNotNull(time.time());
        assertTrue(time.time().matches("\\d{2}:\\d{2}:\\d{2}"));
    }

    @Test
    void shouldCalculateDaysBetweenAndValidateInput() {
        DaysBetweenResult valid = dateTimeTools.calculateDaysBetween("2026-01-01", "2026-01-15");
        assertTrue(valid.success());
        assertEquals(14L, valid.daysBetween());

        DaysBetweenResult invalid = dateTimeTools.calculateDaysBetween("not-a-date", "2026-01-15");
        assertFalse(invalid.success());
        assertNotNull(invalid.error());
    }
}
