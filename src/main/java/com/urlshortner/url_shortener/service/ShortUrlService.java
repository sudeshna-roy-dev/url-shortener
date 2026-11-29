package com.urlshortner.url_shortener.service;

import com.urlshortner.url_shortener.entity.ShortUrl;
import com.urlshortner.url_shortener.event.ClickEvent;
import com.urlshortner.url_shortener.exception.ShortUrlInactiveException;
import com.urlshortner.url_shortener.exception.ShortUrlNotFoundException;
import com.urlshortner.url_shortener.producer.ClickEventProducer;
import com.urlshortner.url_shortener.repository.ShortUrlRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class ShortUrlService {

    private final ShortUrlRepository repository;
    private final ShortCodeGenerator codeGenerator;
    private final StringRedisTemplate redisTemplate;
    private final ClickEventProducer clickEventProducer;

    public ShortUrlService(
            ShortUrlRepository repository,
            ShortCodeGenerator codeGenerator, StringRedisTemplate redisTemplate, ClickEventProducer clickEventProducer) {
        this.repository = repository;
        this.codeGenerator = codeGenerator;
        this.redisTemplate = redisTemplate;
        this.clickEventProducer = clickEventProducer;
    }



    public ShortUrl createShortUrl(String originalUrl) {

        for (int attempt = 0; attempt < 5; attempt++) {

            String shortCode = codeGenerator.generateCode();

            if (repository.existsByShortCode(shortCode)) {
                continue;
            }

            ShortUrl shortUrl = new ShortUrl();
            shortUrl.setOriginalUrl(originalUrl);
            shortUrl.setShortCode(shortCode);

            try {
                return repository.save(shortUrl);
            } catch (DataIntegrityViolationException exception) {
                // Another request may have inserted the same code.
                // Retry with a newly generated code.
            }
        }

        throw new IllegalStateException(
                "Unable to generate a unique short code. Please try again."
        );
    }

    public String getOriginalUrl(String shortCode) {

        //firstly checking in cached memory
        String cachedUrl = redisTemplate.opsForValue().get(shortCode);
        //cache hit
        if (cachedUrl != null) {

            recordClick(shortCode);
            return cachedUrl;
        }

        ShortUrl shortUrl = repository.findByShortCode(shortCode)
                .orElseThrow(() ->
                        new ShortUrlNotFoundException("Short URL not found"));

        if (!shortUrl.isActive()) {
            throw new ShortUrlInactiveException("Short URL is inactive");
        }
        //saving in cache before returning(in case of cache miss)
        redisTemplate.opsForValue().set(shortCode, shortUrl.getOriginalUrl(),
                Duration.ofMinutes(30));

        recordClick(shortCode);
        return shortUrl.getOriginalUrl();
    }

    //for analytics
    private void recordClick(String shortCode) {
        ClickEvent clickEvent = new ClickEvent(shortCode, null, null);
        clickEventProducer.publishClickEvent(clickEvent);
    }
}
