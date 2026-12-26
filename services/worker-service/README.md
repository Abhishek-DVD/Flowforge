
# Task Handler Interface
We'll use the Strategy Design Pattern so each node type has its own execution logic.


# flow till now in phase 4
Execution Service->Publishes TaskCommand->Kafka: workflow-task-commands->Worker Service->TaskCommandConsumer → TaskExecutionService → Handler->Kafka:workflow-task-results->Publishes TaskResult->Execution Service

# What is manual acknowledgment?
- Worker receives a Kafka message.
- Executes the task.
- Publishes the result.
- Only then acknowledges the original message.
- If processing fails before acknowledgment, Kafka can redeliver it.

- In Kafka, acknowledgment means telling Kafka that the consumer has successfully processed a particular message.
- Once acknowledged, Kafka can commit the consumer offset, meaning the consumer has finished processing that message.

- Our current executeTask() catches task-handler exceptions and publishes a FAILED result instead of throwing them. Therefore, those task failures will still be acknowledged—which is intentional because Execution Service handles task retries.

Malformed messages or failures publishing the result will not be acknowledged.

- building the docker image
docker compose up -d --build worker-service

retry mechanism
START task executes successfully.
HTTP task fails because the configured URL is invalid.
Execution Service retries the failed task.
attempt_count increments correctly to 3.
After exhausting retries, the task becomes FAILED.
Parent execution transitions to FAILED.
Parent execution stores the final error message.

- docker exec flowforge-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic workflow-task-commands.DLT --partitions 1 --replication-factor 1
- creating DLT topic.

- describe the architecture as at-least-once Kafka delivery with idempotent processing, lease-based fencing, transactional outbox and DLT recovery—not exactly-once execution.
