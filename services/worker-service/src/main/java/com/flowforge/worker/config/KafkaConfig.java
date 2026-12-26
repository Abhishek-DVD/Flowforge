package com.flowforge.worker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory,
            DefaultErrorHandler kafkaErrorHandler) {

        var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();

        factory.setConsumerFactory(consumerFactory);

        factory.getContainerProperties().setAckMode(
                ContainerProperties.AckMode.MANUAL);

        factory.setCommonErrorHandler(kafkaErrorHandler);

        return factory;
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<String, String> kafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, exception) -> new TopicPartition(
                        record.topic() + ".DLT",
                        record.partition()));

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                recoverer,
                new FixedBackOff(2000L, 2L));

        return errorHandler;
    }
}

// manual acknowledgment + errorhandler
// a failed message could be retried repeatedly. We need controlled retries.

// kafkaErrorHandler
// - First processing attempt.
// - Retry after 2 seconds.
// - Retry after another 2 seconds.
// - After two retries, the message is considered exhausted.
// That's three total processing attempts.
// later we will use DLT .

// Worker receives a message.
// If processing succeeds, it acknowledges the message.
// If processing throws an exception, the error handler retries it.
// After two retries, processing stops and the error is logged/handled according
// to the configured error-handler behavior.

//kafkaErrorHandler
// - First processing attempt.
// - Retry after 2 seconds.
// - Retry after another 2 seconds.
// - After two retries, the message is considered exhausted.
// retries exhausted, the message is sent to a dead-letter topic (DLT) for further analysis or handling.
