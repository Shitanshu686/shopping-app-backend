package com.shitanshu.shopping.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.AbstractMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.test.util.ReflectionTestUtils;

class KafkaConsumerConfigTest {

    @Test
    void shouldConfigureProductionKafkaListenerContainer() {
        KafkaConsumerConfig config = new KafkaConsumerConfig();
        ReflectionTestUtils.setField(config, "bootstrapServers", "localhost:9092");

        ConsumerFactory<String, Object> consumerFactory =
                config.consumerFactory();

        assertInstanceOf(DefaultKafkaConsumerFactory.class, consumerFactory);

        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafkaTemplate =
                org.mockito.Mockito.mock(KafkaTemplate.class);

        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
                config.kafkaListenerContainerFactory(consumerFactory, kafkaTemplate);

        assertNotNull(factory);
        assertSame(consumerFactory, factory.getConsumerFactory());

        assertEquals(
                ContainerProperties.AckMode.MANUAL_IMMEDIATE,
                factory.getContainerProperties().getAckMode()
        );

        AbstractMessageListenerContainer<String, Object> container =
                factory.createContainer("shopease-config-test-topic");

        assertNotNull(container);
        assertInstanceOf(
                DefaultErrorHandler.class,
                container.getCommonErrorHandler()
        );
    }
}
