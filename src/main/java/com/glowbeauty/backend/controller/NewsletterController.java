package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.ApiMessageResponse;
import com.glowbeauty.backend.dto.NewsletterRequest;
import com.glowbeauty.backend.entity.NewsletterSubscriber;
import com.glowbeauty.backend.repository.NewsletterSubscriberRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/newsletter")
public class NewsletterController {

    private final NewsletterSubscriberRepository subscriberRepository;

    public NewsletterController(NewsletterSubscriberRepository subscriberRepository) {
        this.subscriberRepository = subscriberRepository;
    }

    @PostMapping("/subscribe")
    public ResponseEntity<ApiMessageResponse> subscribe(@Valid @RequestBody NewsletterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (subscriberRepository.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.ok(new ApiMessageResponse(true, "You are already subscribed to Glow Beauty Club!"));
        }

        subscriberRepository.save(new NewsletterSubscriber(email));
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiMessageResponse(true, "Thank you for subscribing! Check your inbox for GLOW20 coupon."));
    }
}
