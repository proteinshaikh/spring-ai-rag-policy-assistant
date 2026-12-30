package com.zeeshan.policy;

import java.util.concurrent.ThreadLocalRandom;

import org.springframework.web.bind.annotation.*;

/**
 * Handles the buttons, such as "Apply". A real bank would call its own system here.
 */
@RestController
class RequestController {

    record BankRequest(Card.RequestType type) {
    }

    record Receipt(String reference, String message) {
    }

    @PostMapping("/requests")
    Receipt create(@RequestBody BankRequest request) {
        var message = switch (request.type()) {
            case CREDIT_CARD -> "Card application received.";
            case LOAN -> "Loan application received.";
            case BLOCK_CARD -> "Card block requested.";
            case CALLBACK -> "Call back requested.";
        };
        var reference = "KB-" + ThreadLocalRandom.current().nextInt(100_000, 1_000_000);
        return new Receipt(reference, message);
    }
}
