
package com.urlshortner.url_shortener.event;

import java.time.Instant;
import java.util.UUID;

public class ClickEvent {

    private UUID eventId;
    private String shortCode;
    private Instant clickedAt;
    private String source;
    private String medium;
    private String campaign;

    public ClickEvent(String shortCode, String source, String medium, String campaign) {
        this.eventId = UUID.randomUUID();
        this.shortCode = shortCode;
        this.clickedAt = Instant.now();
        this.source = source;
        this.medium = medium;
        this.campaign = campaign;
    }
    public ClickEvent() {
    }
    public UUID getEventId() {
        return eventId;
    }

    public void setEventId(UUID eventId) {
        this.eventId = eventId;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public Instant getClickedAt() {
        return clickedAt;
    }

    public void setClickedAt(Instant clickedAt) {
        this.clickedAt = clickedAt;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getMedium() {
        return medium;
    }

    public void setMedium(String medium) {
        this.medium = medium;
    }

    public String getCampaign() {
        return campaign;
    }

    public void setCampaign(String campaign) {
        this.campaign = campaign;
    }
}
