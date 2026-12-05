package com.eventpulse.service.dto;

/** Personal participation totals for the signed-in student. */
public record StudentOverview(
        int confirmedRegistrations,
        int upcomingRegistrations,
        int present,
        int absent,
        int unmarked) {

    public double attendanceRate() {
        int marked = present + absent;
        return marked == 0 ? 0 : present * 100.0 / marked;
    }
}
