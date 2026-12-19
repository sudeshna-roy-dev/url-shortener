
package com.urlshortner.url_shortener.producer;

import com.urlshortner.url_shortener.event.ClickEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ClickEventProducer {

    private final KafkaTemplate<String, ClickEvent> kafkaTemplate;

    public ClickEventProducer(KafkaTemplate<String, ClickEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishClickEvent(ClickEvent clickEvent) {

        kafkaTemplate.send(
                "url-click-events",
                clickEvent.getShortCode(),
                clickEvent
        ).whenComplete((result, exception) -> {

            if (exception != null) {
                log.error(
                        "Failed to publish click event for shortCode: {}",
                        clickEvent.getShortCode(),
                        exception
                );
            }
        });
    }
}
