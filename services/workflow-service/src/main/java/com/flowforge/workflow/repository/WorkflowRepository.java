package com.flowforge.workflow.repository;

import com.flowforge.workflow.entity.Workflow;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowRepository extends JpaRepository<Workflow, UUID> {

    List<Workflow> findByOwnerId(UUID ownerId);
    // This ensures users can access only their own workflows.
    Optional<Workflow> findByIdAndOwnerId(UUID id, UUID ownerId);
    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);
}
