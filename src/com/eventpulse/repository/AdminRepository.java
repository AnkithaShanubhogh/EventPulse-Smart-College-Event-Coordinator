package com.eventpulse.repository;

import com.eventpulse.model.Admin;

import java.util.Optional;

public interface AdminRepository extends Repository<Admin> {

    Optional<Admin> findByUsername(String username);
}
