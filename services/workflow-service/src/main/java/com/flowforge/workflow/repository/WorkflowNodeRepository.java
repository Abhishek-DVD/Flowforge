package com.flowforge.workflow.repository;

import com.flowforge.workflow.entity.WorkflowNode;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowNodeRepository extends JpaRepository<WorkflowNode, UUID> {

    List<WorkflowNode> findByWorkflowId(UUID workflowId);

    boolean existsByWorkflowIdAndNodeKey(UUID workflowId, String nodeKey);

    Optional<WorkflowNode> findByIdAndWorkflowId(UUID id, UUID workflowId);

    long countByWorkflowId(UUID workflowId);

    boolean existsByWorkflowIdAndNodeType(
        UUID workflowId, String nodeType);

}
