package com.audionovelashero.api.catalog.service;

import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.repository.WorkRepository;
import com.audionovelashero.api.common.exception.ResourceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WorkLookupService {

    private final WorkRepository workRepository;

    public WorkLookupService(WorkRepository workRepository) {
        this.workRepository = workRepository;
    }

    public Work getWorkOrThrow(UUID workId) {
        return workRepository.findById(workId)
                .orElseThrow(() -> new ResourceNotFoundException("Obra", workId));
    }

    public Work getWorkWithAuthorOrThrow(UUID workId) {
        return workRepository.findWithAuthorById(workId)
                .orElseThrow(() -> new ResourceNotFoundException("Obra", workId));
    }
}
