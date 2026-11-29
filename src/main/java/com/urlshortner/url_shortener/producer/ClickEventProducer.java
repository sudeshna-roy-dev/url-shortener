package com.urlshortner.url_shortener.producer;

import com.urlshortner.url_shortener.event.ClickEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ClickEventProducer {

    private final KafkaTemplate<String, ClickEvent> kafkaTemplate;

    public ClickEventProducer(KafkaTemplate<String, ClickEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishClickEvent(ClickEvent clickEvent) {

        kafkaTemplate.send("url-click-events", clickEvent.getShortCode(), clickEvent);
    }
}