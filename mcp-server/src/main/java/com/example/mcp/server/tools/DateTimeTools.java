package com.example.mcp.server.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Date and Time MCP Tools built on the standard {@code java.time} API.
 *
 * <h3>Teaching Guide (How this tool works in MCP + Gemini)</h3>
 * <ul>
 *   <li><b>What it does:</b> Provides the real-time current date, current time, and exact day
 *       differences between two ISO-8601 dates ({@code yyyy-MM-dd}).</li>
 *   <li><b>How it is registered:</b> Exposed via {@code MethodToolCallbackProvider} in
 *       {@code McpServerConfig}.</li>
 *   <li><b>How MCP exposes it:</b> Published in {@code tools/list} with parameter descriptions
 *       specifying ISO-8601 format so the LLM passes valid date strings.</li>
 *   <li><b>How the client discovers it:</b> Discovered automatically during MCP Client startup.</li>
 *   <li><b>How Gemini decides to invoke it:</b> LLMs have a static knowledge cutoff and cannot
 *       reliably perform calendar math or know "today's date". Gemini calls these tools whenever
 *       temporal accuracy is required.</li>
 *   <li><b>How the result is returned:</b> Returns structured JSON records ({@link DateResult},
 *       {@link TimeResult}, {@link DaysBetweenResult}) over STDIO back to Gemini.</li>
 * </ul>
 */
@Component
public class DateTimeTools {

    public record DateResult(String date, String dayOfWeek, String timeZone) {
    }

    public record TimeResult(String time, String timeZone) {
    }

    public record DaysBetweenResult(
            boolean success,
            String startDate,
            String endDate,
            Long daysBetween,
            String error
    ) {
    }

    @Tool(name = "get_current_date", description = "Get the current local date in ISO-8601 format (yyyy-MM-dd) along with the day of the week.")
    public DateResult getCurrentDate() {
        LocalDate today = LocalDate.now();
        return new DateResult(
                today.format(DateTimeFormatter.ISO_LOCAL_DATE),
                today.getDayOfWeek().name(),
                ZoneId.systemDefault().getId()
        );
    }

    @Tool(name = "get_current_time", description = "Get the current local time in HH:mm:ss format and the system time zone.")
    public TimeResult getCurrentTime() {
        LocalTime now = LocalTime.now();
        return new TimeResult(
                now.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                ZoneId.systemDefault().getId()
        );
    }

    @Tool(name = "calculate_days_between", description = "Calculate the exact number of days between two ISO-8601 dates (yyyy-MM-dd).")
    public DaysBetweenResult calculateDaysBetween(
            @ToolParam(description = "Start date in yyyy-MM-dd format (e.g., 2026-01-01)") String startDate,
            @ToolParam(description = "End date in yyyy-MM-dd format (e.g., 2026-12-31)") String endDate) {
        if (startDate == null || startDate.isBlank() || endDate == null || endDate.isBlank()) {
            return new DaysBetweenResult(false, startDate, endDate, null,
                    "Both startDate and endDate must be provided in yyyy-MM-dd format.");
        }
        try {
            LocalDate start = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
            LocalDate end = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
            long days = ChronoUnit.DAYS.between(start, end);
            return new DaysBetweenResult(true, start.toString(), end.toString(), days, null);
        } catch (DateTimeParseException ex) {
            return new DaysBetweenResult(false, startDate, endDate, null,
                    "Invalid date format. Expected yyyy-MM-dd: " + ex.getMessage());
        }
    }
}
