package com.eventpulse.service.dto;

import java.time.LocalDate;

/** One row in the dashboard activity timeline. */
public record TimelineEntry(String title, String detail, LocalDate date, String tone) {
}
