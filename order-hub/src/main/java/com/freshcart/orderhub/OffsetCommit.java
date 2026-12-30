package com.freshcart.orderhub;

import org.apache.camel.Header;
import org.apache.camel.component.kafka.consumer.KafkaManualCommit;
import org.springframework.stereotype.Component;

@Component
public class OffsetCommit {

    public void commit(@Header("CamelKafkaManualCommit") KafkaManualCommit manual) {
        if (manual != null) {
            manual.commit();
        }
    }
}
