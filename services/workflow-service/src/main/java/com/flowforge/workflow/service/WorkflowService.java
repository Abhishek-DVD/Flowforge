package com.flowforge.workflow.service;

import com.flowforge.workflow.dto.CreateWorkflowRequest;
import com.flowforge.workflow.dto.UpdateWorkflowRequest;
import com.flowforge.workflow.dto.WorkflowResponse;
import com.flowforge.workflow.entity.NodeType;
import com.flowforge.workflow.entity.Workflow;
import com.flowforge.workflow.entity.WorkflowEdge;
import com.flowforge.workflow.entity.WorkflowNode;
import com.flowforge.workflow.entity.WorkflowStatus;
import com.flowforge.workflow.repository.WorkflowNodeRepository;
import com.flowforge.workflow.repository.WorkflowRepository;
import com.flowforge.workflow.repository.WorkflowEdgeRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

@Service
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final WorkflowNodeRepository nodeRepository;
    private final WorkflowEdgeRepository edgeRepository;

    public WorkflowService(WorkflowRepository workflowRepository, WorkflowNodeRepository nodeRepository,
            WorkflowEdgeRepository edgeRepository) {
        this.workflowRepository = workflowRepository;
        this.nodeRepository = nodeRepository;
        this.edgeRepository = edgeRepository;
    }

    @Transactional
    public WorkflowResponse createWorkflow(
            CreateWorkflowRequest request, UUID ownerId) {

        Workflow workflow = new Workflow();
        workflow.setName(request.name());
        workflow.setDescription(request.description());
        workflow.setOwnerId(ownerId);

        Workflow saved = workflowRepository.save(workflow);

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WorkflowResponse> getMyWorkflows(UUID ownerId) {

        return workflowRepository.findByOwnerId(ownerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkflowResponse getWorkflow(UUID id, UUID ownerId) {

        Workflow workflow = workflowRepository
                .findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workflow not found"));

        return mapToResponse(workflow);
    }

    @Transactional
    public WorkflowResponse updateWorkflow(
            UUID id, UUID ownerId, UpdateWorkflowRequest request) {

        Workflow workflow = workflowRepository
                .findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new RuntimeException("Workflow not found"));

        workflow.setName(request.name());
        workflow.setDescription(request.description());

        workflow.setVersionNumber(workflow.getVersionNumber() + 1);
        return mapToResponse(workflowRepository.save(workflow));
    }

    @Transactional
    public void deleteWorkflow(UUID id, UUID ownerId) {

        Workflow workflow = workflowRepository
                .findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new RuntimeException("Workflow not found"));

        workflowRepository.delete(workflow);
    }

    @Transactional
    public WorkflowResponse activateWorkflow(UUID id, UUID ownerId) {
        Workflow workflow = getOwnedWorkflow(id, ownerId);

        if (workflow.getStatus() == WorkflowStatus.ARCHIVED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Archived workflow cannot be activated");
        }

        long nodeCount = nodeRepository.countByWorkflowId(id);

        if (nodeCount == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Workflow must contain at least one node");
        }

        boolean hasStartNode = nodeRepository.existsByWorkflowIdAndNodeType(id, "START");

        if (!hasStartNode) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Workflow must contain a START node");
        }

        validateGraph(id);

        workflow.setStatus(WorkflowStatus.ACTIVE);
        return mapToResponse(workflowRepository.save(workflow));
    }

    @Transactional
    public WorkflowResponse deactivateWorkflow(UUID id, UUID ownerId) {
        Workflow workflow = getOwnedWorkflow(id, ownerId);

        if (workflow.getStatus() != WorkflowStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only active workflows can be deactivated");
        }

        workflow.setStatus(WorkflowStatus.INACTIVE);
        return mapToResponse(workflowRepository.save(workflow));
    }

    @Transactional
    public WorkflowResponse archiveWorkflow(UUID id, UUID ownerId) {
        Workflow workflow = getOwnedWorkflow(id, ownerId);

        workflow.setStatus(WorkflowStatus.ARCHIVED);
        return mapToResponse(workflowRepository.save(workflow));
    }

    // we check first wether it has start node(1) or not.
    // then we create a graph and check if all nodes are reachable from start node
    // using BFS. If not, we throw an exception.
    private void validateGraph(UUID workflowId) {

        List<WorkflowNode> nodes = nodeRepository.findByWorkflowId(workflowId);

        List<WorkflowEdge> edges = edgeRepository.findByWorkflowId(workflowId);

        List<WorkflowNode> startNodes = nodes.stream()
                .filter(n -> "START".equals(n.getNodeType()))
                .toList();

        if (startNodes.size() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Workflow must have exactly one START node");
        }

        UUID startId = startNodes.get(0).getId();

        Map<UUID, List<UUID>> graph = new HashMap<>();

        for (WorkflowEdge edge : edges) {
            graph.computeIfAbsent(edge.getSourceNodeId(),
                    k -> new ArrayList<>()).add(edge.getTargetNodeId());
        }

        Set<UUID> visited = new HashSet<>();
        Queue<UUID> queue = new LinkedList<>();

        queue.add(startId);
        visited.add(startId);

        while (!queue.isEmpty()) {
            UUID current = queue.poll();

            for (UUID next : graph.getOrDefault(current, List.of())) {
                if (visited.add(next)) {
                    queue.add(next);
                }
            }
        }

        if (visited.size() != nodes.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All nodes must be reachable from START");
        }
    }

    private Workflow getOwnedWorkflow(UUID id, UUID ownerId) {
        return workflowRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workflow not found"));
    }

    private WorkflowResponse mapToResponse(Workflow workflow) {

        return new WorkflowResponse(
                workflow.getId(),
                workflow.getName(),
                workflow.getDescription(),
                workflow.getStatus(),
                workflow.getOwnerId(),
                workflow.getVersionNumber(),
                workflow.getCreatedAt(),
                workflow.getUpdatedAt());
    }
}
