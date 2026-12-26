package com.flowforge.workflow.controller;

import com.flowforge.workflow.dto.CreateEdgeRequest;
import com.flowforge.workflow.dto.CreateNodeRequest;
import com.flowforge.workflow.dto.CreateWorkflowRequest;
import com.flowforge.workflow.dto.EdgeResponse;
import com.flowforge.workflow.dto.NodeResponse;
import com.flowforge.workflow.dto.UpdateEdgeRequest;
import com.flowforge.workflow.dto.UpdateNodeRequest;
import com.flowforge.workflow.dto.UpdateWorkflowRequest;
import com.flowforge.workflow.dto.WorkflowGraphResponse;
import com.flowforge.workflow.dto.WorkflowResponse;
import com.flowforge.workflow.service.WorkflowGraphService;
import com.flowforge.workflow.service.WorkflowService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowService workflowService;
    private final WorkflowGraphService workflowGraphService;

    public WorkflowController(
            WorkflowService workflowService,
            WorkflowGraphService workflowGraphService) {
        this.workflowService = workflowService;
        this.workflowGraphService = workflowGraphService;
    }

    @PostMapping
    public ResponseEntity<WorkflowResponse> createWorkflow(
            @Valid @RequestBody CreateWorkflowRequest request,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workflowService.createWorkflow(request, ownerId));
    }

    @GetMapping
    public ResponseEntity<List<WorkflowResponse>> getMyWorkflows(
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowService.getMyWorkflows(ownerId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkflowResponse> getWorkflow(
            @PathVariable UUID id,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowService.getWorkflow(id, ownerId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WorkflowResponse> updateWorkflow(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateWorkflowRequest request,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowService.updateWorkflow(id, ownerId, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWorkflow(
            @PathVariable UUID id,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        workflowService.deleteWorkflow(id, ownerId);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{workflowId}/nodes")
    public ResponseEntity<NodeResponse> createNode(
            @PathVariable UUID workflowId,
            @Valid @RequestBody CreateNodeRequest request,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        NodeResponse response = workflowGraphService.createNode(
                workflowId, ownerId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{workflowId}/edges")
    public ResponseEntity<EdgeResponse> createEdge(
            @PathVariable UUID workflowId,
            @Valid @RequestBody CreateEdgeRequest request,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        EdgeResponse response = workflowGraphService.createEdge(
                workflowId, ownerId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{workflowId}/graph")
    public ResponseEntity<WorkflowGraphResponse> getWorkflowGraph(
            @PathVariable UUID workflowId,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowGraphService.getWorkflowGraph(workflowId, ownerId));
    }

    @PutMapping("/{workflowId}/nodes/{nodeId}")
    public ResponseEntity<NodeResponse> updateNode(
            @PathVariable UUID workflowId,
            @PathVariable UUID nodeId,
            @Valid @RequestBody UpdateNodeRequest request,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowGraphService.updateNode(
                        workflowId, nodeId, ownerId, request));
    }

    @PutMapping("/{workflowId}/edges/{edgeId}")
    public ResponseEntity<EdgeResponse> updateEdge(
            @PathVariable UUID workflowId,
            @PathVariable UUID edgeId,
            @Valid @RequestBody UpdateEdgeRequest request,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowGraphService.updateEdge(
                        workflowId, edgeId, ownerId, request));
    }

    @DeleteMapping("/{workflowId}/nodes/{nodeId}")
    public ResponseEntity<Void> deleteNode(
            @PathVariable UUID workflowId,
            @PathVariable UUID nodeId,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        workflowGraphService.deleteNode(workflowId, nodeId, ownerId);

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{workflowId}/edges/{edgeId}")
    public ResponseEntity<Void> deleteEdge(
            @PathVariable UUID workflowId,
            @PathVariable UUID edgeId,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        workflowGraphService.deleteEdge(workflowId, edgeId, ownerId);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<WorkflowResponse> activateWorkflow(
            @PathVariable UUID id,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowService.activateWorkflow(id, ownerId));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<WorkflowResponse> deactivateWorkflow(
            @PathVariable UUID id,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowService.deactivateWorkflow(id, ownerId));
    }

    @PostMapping("/{id}/archive")
    public ResponseEntity<WorkflowResponse> archiveWorkflow(
            @PathVariable UUID id,
            Authentication authentication) {

        UUID ownerId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                workflowService.archiveWorkflow(id, ownerId));
    }
}
