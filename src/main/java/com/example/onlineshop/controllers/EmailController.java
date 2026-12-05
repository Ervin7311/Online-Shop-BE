package com.example.onlineshop.controllers;

import com.example.onlineshop.entitetes.Order;
import com.example.onlineshop.repositories.OrderRepository;
import com.example.onlineshop.services.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
public class EmailController {

    private final EmailService emailService;
    private final OrderRepository orderRepository;

    @GetMapping("/test/{orderId}")
    public String sendTestEmail(@PathVariable Long orderId) {
        try {
            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() ->
                            new RuntimeException("Order not found"));

            emailService.sendOrderConfirmation(order);

            return "Email sent successfully!";

        } catch (Exception e) {
            return "Failed to send email: " + e.getMessage();
        }
    }
}