# We'll use the topics already planned:
- workflow-task-commands — Execution Service sends tasks to workers.
- workflow-task-results — Workers publish task results.
- workflow-notifications — execution-related notifications.

# Why StringSerializer for now? We'll initially send JSON payloads as strings. This keeps the Kafka setup simple; we'll introduce structured event DTOs when implementing task execution.

# Column	Purpose
id	Unique execution ID
workflow_id	Original workflow ID
workflow_version	Version executed
user_id	User who started it
status	Current execution state
workflow_snapshot	Complete graph copied at execution start
started_at	Actual execution start time
completed_at	Completion time
error_message	Failure details

# Why store workflow_snapshot?
Suppose workflow version 3 is executed. Later, the user deactivates it and edits it to version 4.
The existing execution must still represent version 3. Therefore, Execution Service stores a JSON snapshot instead of repeatedly fetching the latest graph from Workflow Service.

# We're using Hibernate 7's JSON mapping, just as we did in Workflow Service. No custom JSON converter is required.

# Before starting an execution, Execution Service needs to:
1. Verify that the workflow exists and belongs to the requesting user.
2. Check that its status is ACTIVE.
3. Fetch its graph (nodes and edges).
4. Store the graph as an immutable snapshot.


# Flow for execution
1.Client / Postman
Sends execution request with JWT

2.Execution Service
Forwards the same JWT

3.Workflow Service
Checks ownership, status and returns graph

4.Execution Service
Stores workflow snapshot in its own database

# sworkflow_execution_tasks
# Column	Purpose
execution_id	Parent workflow execution
node_id	Original workflow node ID
node_key	Node identifier from the graph
node_type	HTTP, EMAIL, etc.
status	Individual node execution status
input_data	Data sent to the worker
output_data	Result returned by the worker
attempt_count	Number of execution attempts
error_message	Failure details

# One workflow execution can contain many node executions. This is a one-to-many relationship.


# WorkflowExecution tracks the entire workflow run.
# WorkflowExecutionTask tracks each individual node's execution.
# For example, one execution can have 5 task records, each with its own status and output.

# Feature	Status for phase - 3
* Workflow integration and snapshot
* Execution APIs and ownership
* Task initialization and DAG ordering
* Kafka command publishing
* Task result consumption
* Retry handling
* Cancellation
* Basic crash recovery

# we are using pessimistic locking in WorkflowExecutionTaskRepository
- Suppose two identical Kafka results arrive simultaneously:
1. First transaction locks the task row.
2. Second transaction waits.
3. First transaction marks it COMPLETED and commits.
4. Second transaction reads the updated status and rejects the duplicate.
This also protects against stale retry results.

The transaction now protects this sequence:
1. Lock task row.
2. Validate status and attempt number.
3. Schedule retry or mark task FAILED.
4. Update parent execution if retries are exhausted.
5. Commit and release the lock.
