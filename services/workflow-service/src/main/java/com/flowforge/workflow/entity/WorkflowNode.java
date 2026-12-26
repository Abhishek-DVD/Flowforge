package com.flowforge.workflow.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "workflow_nodes", uniqueConstraints = {
        @UniqueConstraint(name = "uk_workflow_node_key", columnNames = { "workflow_id", "node_key" })
})
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class WorkflowNode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "workflow_id", nullable = false)
    private UUID workflowId;

    @Column(name = "node_key", nullable = false, length = 100)
    private String nodeKey;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "node_type", nullable = false, length = 50)
    private String nodeType;

    // Hibernate 7 supports this JSON mapping, so we don't need a custom converter.
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> configuration = new HashMap<>();

    @Column(name = "position_x")
    private Integer positionX = 0;

    @Column(name = "position_y")
    private Integer positionY = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    // Generate getters and setters using Eclipse.
}

// Map<String, Object>: represents JSON as Java key-value pairs.
// @JdbcTypeCode(SqlTypes.JSON): tells Hibernate to serialize the Map into JSON when saving and deserialize JSON into a Map when reading.
// columnDefinition = "jsonb": tells Hibernate the PostgreSQL column type.
