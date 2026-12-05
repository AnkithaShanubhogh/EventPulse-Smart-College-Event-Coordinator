package com.eventpulse.service.dto;

/** Aggregated numbers for the dashboard. */
public record DashboardStats(
        int totalEvents,
        int confirmedRegistrations,
        int totalCapacity,
        int availableSeats,
        int presentCount,
        int absentCount,
        int unmarkedCount) {

    /** Present as a percentage of participants whose attendance is already marked. */
    public double attendanceRate() {
        int marked = presentCount + absentCount;
        return marked == 0 ? 0 : presentCount * 100.0 / marked;
    }
}
