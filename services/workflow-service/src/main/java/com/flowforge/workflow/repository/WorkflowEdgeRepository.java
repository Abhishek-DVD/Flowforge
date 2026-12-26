
package com.flowforge.workflow.repository;

import com.flowforge.workflow.entity.WorkflowEdge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WorkflowEdgeRepository extends JpaRepository<WorkflowEdge, UUID> {

    List<WorkflowEdge> findByWorkflowId(UUID workflowId);

    List<WorkflowEdge> findByWorkflowIdAndSourceNodeIdOrWorkflowIdAndTargetNodeId(
            UUID sourceWorkflowId,
            UUID sourceNodeId,
            UUID targetWorkflowId,
            UUID targetNodeId
    );

    boolean existsByWorkflowIdAndSourceNodeIdAndTargetNodeId(
            UUID workflowId,
            UUID sourceNodeId,
            UUID targetNodeId
    );
}
