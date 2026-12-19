
package com.urlshortner.url_shortener.service;

import com.urlshortner.url_shortener.dto.CreateUrlRequest;
import com.urlshortner.url_shortener.entity.ShortUrl;
import com.urlshortner.url_shortener.event.ClickEvent;
import com.urlshortner.url_shortener.exception.ShortUrlInactiveException;
import com.urlshortner.url_shortener.exception.ShortUrlNotFoundException;
import com.urlshortner.url_shortener.producer.ClickEventProducer;
import com.urlshortner.url_shortener.repository.ShortUrlRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class ShortUrlService {

    private final ShortUrlRepository repository;
    private final ShortCodeGenerator codeGenerator;
    private final StringRedisTemplate redisTemplate;
    private final ClickEventProducer clickEventProducer;

    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    public ShortUrlService(
            ShortUrlRepository repository,
            ShortCodeGenerator codeGenerator,
            StringRedisTemplate redisTemplate,
            ClickEventProducer clickEventProducer) {

        this.repository = repository;
        this.codeGenerator = codeGenerator;
        this.redisTemplate = redisTemplate;
        this.clickEventProducer = clickEventProducer;
    }

    public ShortUrl createShortUrl(CreateUrlRequest request) {

        for (int attempt = 0; attempt < 5; attempt++) {

            String shortCode = codeGenerator.generateCode();

            if (repository.existsByShortCode(shortCode)) {
                continue;
            }

            ShortUrl shortUrl = new ShortUrl();

            shortUrl.setOriginalUrl(request.getOriginalUrl());
            shortUrl.setShortCode(shortCode);

            shortUrl.setUtmSource(request.getUtmSource());
            shortUrl.setUtmMedium(request.getUtmMedium());
            shortUrl.setUtmCampaign(request.getUtmCampaign());

            try {
                return repository.save(shortUrl);
            } catch (DataIntegrityViolationException exception) {
                // Retry if another request generated the same short code.
            }
        }

        throw new IllegalStateException(
                "Unable to generate a unique short code. Please try again."
        );
    }

    public String getOriginalUrl(String shortCode) {

        // 1. Check PostgreSQL for the URL and its active status.
        ShortUrl shortUrl = repository.findByShortCode(shortCode)
                .orElseThrow(() ->
                        new ShortUrlNotFoundException("Short URL not found"));

        if (!shortUrl.isActive()) {
            throw new ShortUrlInactiveException("Short URL is inactive");
        }

        // 2. Try Redis cache.
        try {
            String cachedUrl = redisTemplate.opsForValue().get(shortCode);

            if (cachedUrl != null) {

                String source = getCachedUtmValue(shortCode, "source");
                String medium = getCachedUtmValue(shortCode, "medium");
                String campaign = getCachedUtmValue(shortCode, "campaign");

                recordClick(shortCode, source, medium, campaign);

                return cachedUrl;
            }

        } catch (RedisConnectionFailureException exception) {
            // Redis unavailable. Continue using PostgreSQL data.
        }

        // 3. Populate Redis on a best-effort basis.
        try {
            redisTemplate.opsForValue().set(
                    shortCode,
                    shortUrl.getOriginalUrl(),
                    CACHE_TTL
            );

            cacheUtmValue(shortCode, "source", shortUrl.getUtmSource());
            cacheUtmValue(shortCode, "medium", shortUrl.getUtmMedium());
            cacheUtmValue(shortCode, "campaign", shortUrl.getUtmCampaign());

        } catch (RedisConnectionFailureException exception) {
            // Redis failure must not prevent URL redirection.
        }

        // 4. Record click event.
        recordClick(
                shortCode,
                shortUrl.getUtmSource(),
                shortUrl.getUtmMedium(),
                shortUrl.getUtmCampaign()
        );

        return shortUrl.getOriginalUrl();
    }

    private void cacheUtmValue(String shortCode, String field, String value) {

        String key = shortCode + ":utm:" + field;

        if (value != null) {
            redisTemplate.opsForValue().set(key, value, CACHE_TTL);
        } else {
            redisTemplate.delete(key);
        }
    }

    private String getCachedUtmValue(String shortCode, String field) {

        String key = shortCode + ":utm:" + field;

        return redisTemplate.opsForValue().get(key);
    }

    private void recordClick(
            String shortCode,
            String source,
            String medium,
            String campaign) {

        ClickEvent clickEvent = new ClickEvent(
                shortCode,
                source,
                medium,
                campaign
        );

        clickEventProducer.publishClickEvent(clickEvent);
    }

    public void deactivateShortUrl(String shortCode) {

        ShortUrl shortUrl = repository.findByShortCode(shortCode)
                .orElseThrow(() ->
                        new ShortUrlNotFoundException("Short URL not found"));

        shortUrl.setActive(false);
        repository.save(shortUrl);

        try {
            redisTemplate.delete(shortCode);
            redisTemplate.delete(shortCode + ":utm:source");
            redisTemplate.delete(shortCode + ":utm:medium");
            redisTemplate.delete(shortCode + ":utm:campaign");

        } catch (RedisConnectionFailureException exception) {
            // Database remains the source of truth.
            // Redis keys will expire through their configured TTL.
        }
    }
}
