package com.eventpulse.repository;

import com.eventpulse.model.Registration;

import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends Repository<Registration> {

    Optional<Registration> findById(String registrationId);

    Optional<Registration> findByStudentAndEvent(String studentId, String eventId);

    List<Registration> findByEventId(String eventId);

    List<Registration> findByStudentId(String studentId);
}
