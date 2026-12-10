package com.flexora.backend.integration.google;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GoogleConnectionRepository extends JpaRepository<GoogleConnection, Long> {

    Optional<GoogleConnection> findByAppUserId(Integer appUserId);

    void deleteByAppUserId(Integer appUserId);
}
