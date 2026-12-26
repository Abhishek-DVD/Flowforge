# 1. workflow_nodes — Individual steps
Each row represents one step in a workflow.
Column	Purpose
id	Unique ID of the node
workflow_id	Identifies which workflow owns this node
node_key	Unique identifier within a workflow, e.g. http_1
name	Display name, e.g. HTTP Request
node_type	Type of operation, e.g. HTTP, EMAIL, DELAY
configuration	JSON containing node-specific settings
position_x, position_y	Coordinates for displaying the node on the frontend canvas
created_at	Node creation timestamp

# 2. workflow_edges — Connections between steps
Each row represents a connection between two nodes.
Column	Purpose
id	Unique edge ID
workflow_id	Workflow to which this connection belongs
source_node_id	Starting node
target_node_id	Destination node
condition_expression	Optional condition controlling whether this connection is followed

# Suppose an HTTP Request node connects to an Email node.
- source_node_id = HTTP Request node ID
- target_node_id = Email node ID
- condition_expression = response.status == 200
This means the Email node should execute only when the condition evaluates to true.

Workflow = What is the process?
Node = What action should happen?
Edge = Which action connects to which, and under what condition?

# This separation allows us to support sequential execution, parallel branches, and conditional workflows without changing the database design fundamentally.
