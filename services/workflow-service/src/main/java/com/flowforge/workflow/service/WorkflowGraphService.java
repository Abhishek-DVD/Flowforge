package com.flowforge.workflow.service;

import com.flowforge.workflow.dto.*;
import com.flowforge.workflow.entity.*;
import com.flowforge.workflow.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class WorkflowGraphService {

        private final WorkflowRepository workflowRepository;
        private final WorkflowNodeRepository nodeRepository;
        private final WorkflowEdgeRepository edgeRepository;

        public WorkflowGraphService(
                        WorkflowRepository workflowRepository,
                        WorkflowNodeRepository nodeRepository,
                        WorkflowEdgeRepository edgeRepository) {
                this.workflowRepository = workflowRepository;
                this.nodeRepository = nodeRepository;
                this.edgeRepository = edgeRepository;
        }

        private void validateWorkflow(UUID workflowId, UUID ownerId) {
                if (!workflowRepository.existsByIdAndOwnerId(workflowId, ownerId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Workflow not found");
                }
        }

        @Transactional
        public NodeResponse createNode(
                        UUID workflowId, UUID ownerId, CreateNodeRequest request) {

                validateNodeType(request.nodeType());
                validateWorkflowEditable(workflowId, ownerId);

                if (nodeRepository.existsByWorkflowIdAndNodeKey(
                                workflowId, request.nodeKey())) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT, "Node key already exists");
                }

                WorkflowNode node = new WorkflowNode();
                node.setWorkflowId(workflowId);
                node.setNodeKey(request.nodeKey());
                node.setName(request.name());
                node.setNodeType(request.nodeType());
                node.setConfiguration(
                                request.configuration() != null
                                                ? request.configuration()
                                                : new HashMap<>());
                node.setPositionX(
                                request.positionX() != null ? request.positionX() : 0);
                node.setPositionY(
                                request.positionY() != null ? request.positionY() : 0);

                WorkflowNode savedNode = nodeRepository.save(node);
                incrementVersion(workflowId);
                return mapNode(savedNode);
        }

        @Transactional
        public EdgeResponse createEdge(
                        UUID workflowId, UUID ownerId, CreateEdgeRequest request) {

                validateWorkflowEditable(workflowId, ownerId);

                WorkflowNode source = nodeRepository
                                .findByIdAndWorkflowId(
                                                request.sourceNodeId(), workflowId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Source node not found"));

                WorkflowNode target = nodeRepository
                                .findByIdAndWorkflowId(
                                                request.targetNodeId(), workflowId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Target node not found"));

                if (source.getId().equals(target.getId())) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Self-connections are not allowed");
                }

                if (edgeRepository.existsByWorkflowIdAndSourceNodeIdAndTargetNodeId(
                                workflowId, source.getId(), target.getId())) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT, "Connection already exists");
                }

                if (createsCycle(workflowId, source.getId(), target.getId())) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Connection would create a cycle");
                }

                WorkflowEdge edge = new WorkflowEdge();
                edge.setWorkflowId(workflowId);
                edge.setSourceNodeId(source.getId());
                edge.setTargetNodeId(target.getId());
                edge.setConditionExpression(request.conditionExpression());

                WorkflowEdge savedEdge = edgeRepository.save(edge);
                incrementVersion(workflowId);
                return mapEdge(savedEdge);
        }

        // method for getting workflow for a given id
        public WorkflowGraphResponse getWorkflowGraph(
                        UUID workflowId, UUID ownerId) {
                // Do not change getWorkflowGraph(); retrieving a graph should remain allowed.
                validateWorkflow(workflowId, ownerId);

                List<NodeResponse> nodes = nodeRepository
                                .findByWorkflowId(workflowId)
                                .stream()
                                .map(this::mapNode)
                                .toList();

                List<EdgeResponse> edges = edgeRepository
                                .findByWorkflowId(workflowId)
                                .stream()
                                .map(this::mapEdge)
                                .toList();

                Workflow workflow = workflowRepository
                                .findByIdAndOwnerId(workflowId, ownerId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Workflow not found"));

                return new WorkflowGraphResponse(
                                workflowId,
                                workflow.getVersionNumber(),
                                nodes,
                                edges);
        }

        // for updating nodes
        public NodeResponse updateNode(
                        UUID workflowId,
                        UUID nodeId,
                        UUID ownerId,
                        UpdateNodeRequest request) {

                validateNodeType(request.nodeType());
                validateWorkflowEditable(workflowId, ownerId);

                WorkflowNode node = nodeRepository
                                .findByIdAndWorkflowId(nodeId, workflowId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Node not found"));

                node.setName(request.name());
                node.setNodeType(request.nodeType());
                node.setConfiguration(
                                request.configuration() != null
                                                ? request.configuration()
                                                : new HashMap<>());
                node.setPositionX(
                                request.positionX() != null ? request.positionX() : 0);
                node.setPositionY(
                                request.positionY() != null ? request.positionY() : 0);

                WorkflowNode savedNode = nodeRepository.save(node);
                incrementVersion(workflowId);
                return mapNode(savedNode);
        }

        // for updating edges
        @Transactional
        public EdgeResponse updateEdge(
                        UUID workflowId,
                        UUID edgeId,
                        UUID ownerId,
                        UpdateEdgeRequest request) {

                validateWorkflowEditable(workflowId, ownerId);

                WorkflowEdge edge = edgeRepository.findById(edgeId)
                                .filter(e -> e.getWorkflowId().equals(workflowId))
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Edge not found"));

                edge.setConditionExpression(request.conditionExpression());

                WorkflowEdge savedEdge = edgeRepository.save(edge);
                incrementVersion(workflowId);
                return mapEdge(savedEdge);
        }

        // deleting node

        @Transactional
        public void deleteNode(UUID workflowId, UUID nodeId, UUID ownerId) {
                validateWorkflowEditable(workflowId, ownerId);

                WorkflowNode node = nodeRepository
                                .findByIdAndWorkflowId(nodeId, workflowId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Node not found"));

                List<WorkflowEdge> connectedEdges = edgeRepository
                                .findByWorkflowIdAndSourceNodeIdOrWorkflowIdAndTargetNodeId(
                                                workflowId, nodeId,
                                                workflowId, nodeId);

                edgeRepository.deleteAll(connectedEdges);
                nodeRepository.delete(node);

                incrementVersion(workflowId);
        }

        // deleting edge
        public void deleteEdge(
                        UUID workflowId,
                        UUID edgeId,
                        UUID ownerId) {

                validateWorkflowEditable(workflowId, ownerId);

                WorkflowEdge edge = edgeRepository
                                .findById(edgeId)
                                .filter(e -> e.getWorkflowId().equals(workflowId))
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Edge not found"));

                edgeRepository.delete(edge);
                incrementVersion(workflowId);
        }

        private boolean createsCycle(
                        UUID workflowId, UUID sourceId, UUID targetId) {
                // DFS
                Map<UUID, List<UUID>> graph = new HashMap<>();

                for (WorkflowEdge edge : edgeRepository.findByWorkflowId(workflowId)) {
                        graph.computeIfAbsent(edge.getSourceNodeId(),
                                        key -> new ArrayList<>()).add(edge.getTargetNodeId());
                }

                // A cycle occurs if target can already reach source.
                Set<UUID> visited = new HashSet<>();
                Deque<UUID> stack = new ArrayDeque<>();
                stack.push(targetId);

                while (!stack.isEmpty()) {
                        UUID current = stack.pop();

                        if (current.equals(sourceId)) {
                                return true;
                        }

                        if (visited.add(current)) {
                                for (UUID next : graph.getOrDefault(current, List.of())) {
                                        stack.push(next);
                                }
                        }
                }

                return false;
        }

        // Validate that the node type is one of the supported types.
        private void validateNodeType(String nodeType) {
                try {
                        NodeType.valueOf(nodeType.toUpperCase());
                } catch (IllegalArgumentException | NullPointerException e) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Unsupported node type: " + nodeType);
                }
        }

        // validation for workflow editable
        // Our rule will be:
        // - DRAFT: Editable.
        // - INACTIVE: Editable.
        // - ACTIVE: Editing not allowed.
        // - ARCHIVED: Editing not allowed.
        private void validateWorkflowEditable(UUID workflowId, UUID ownerId) {

                Workflow workflow = workflowRepository
                                .findByIdAndOwnerId(workflowId, ownerId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Workflow not found"));

                if (workflow.getStatus() == WorkflowStatus.ACTIVE ||
                                workflow.getStatus() == WorkflowStatus.ARCHIVED) {

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Cannot modify an active or archived workflow");
                }
        }

        // helper for incrementing version number
        private void incrementVersion(UUID workflowId) {

                Workflow workflow = workflowRepository.findById(workflowId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Workflow not found"));

                workflow.setVersionNumber(workflow.getVersionNumber() + 1);

                workflowRepository.save(workflow);
        }

        private NodeResponse mapNode(WorkflowNode node) {
                return new NodeResponse(
                                node.getId(),
                                node.getWorkflowId(),
                                node.getNodeKey(),
                                node.getName(),
                                node.getNodeType(),
                                node.getConfiguration(),
                                node.getPositionX(),
                                node.getPositionY(),
                                node.getCreatedAt());
        }

        private EdgeResponse mapEdge(WorkflowEdge edge) {
                return new EdgeResponse(
                                edge.getId(),
                                edge.getWorkflowId(),
                                edge.getSourceNodeId(),
                                edge.getTargetNodeId(),
                                edge.getConditionExpression());
        }
}

// Workflow must belong to the authenticated user.
// Node keys must be unique within a workflow.
// Both connected nodes must belong to the same workflow.
// A node cannot connect to itself.
// Duplicate connections are rejected.
// Cyclic connections are rejected, preserving our DAG structure.
// Workflow must belong to the authenticated user.
// Node keys must be unique within a workflow.
// Both connected nodes must belong to the same workflow.
// A node cannot connect to itself.
// Duplicate connections are rejected.
// Cyclic connections are rejected, preserving our DAG structure.
