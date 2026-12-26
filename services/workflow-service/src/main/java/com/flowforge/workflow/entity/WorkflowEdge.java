package com.flowforge.workflow.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
    name = "workflow_edges",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_workflow_edge",
            columnNames = {
                "workflow_id",
                "source_node_id",
                "target_node_id"
            }
        )
    }
)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class WorkflowEdge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "workflow_id", nullable = false)
    private UUID workflowId;

    @Column(name = "source_node_id", nullable = false)
    private UUID sourceNodeId;

    @Column(name = "target_node_id", nullable = false)
    private UUID targetNodeId;

    @Column(name = "condition_expression", columnDefinition = "TEXT")
    private String conditionExpression;

    // Generate getters and setters using Eclipse.
}
