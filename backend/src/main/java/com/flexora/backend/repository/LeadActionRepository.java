package com.flexora.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.flexora.backend.entity.LeadAction;

@Repository
public interface LeadActionRepository extends JpaRepository<LeadAction, Integer> {
}
