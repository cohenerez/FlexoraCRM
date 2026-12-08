package com.flexora.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.flexora.backend.model.InteractionLog;

@Service("interactionLogService")
public interface InteractionLogService {

    public Optional<List<InteractionLog>> findInteractionLogByCustomerId(Long customerId);

    public InteractionLog save(InteractionLog log);

    public InteractionLog softDeleteInteractionLog(Long id);    

}
