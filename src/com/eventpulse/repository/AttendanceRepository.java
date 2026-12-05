package com.eventpulse.repository;

import com.eventpulse.model.Attendance;

import java.util.Optional;

public interface AttendanceRepository extends Repository<Attendance> {

    Optional<Attendance> findByRegistrationId(String registrationId);

    void deleteByRegistrationId(String registrationId);
}
