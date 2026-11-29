package com.devoxx.devoxxdemo1.web;

import com.devoxx.devoxxdemo1.service.PaymentService;
import com.devoxx.devoxxdemo1.web.dto.PaymentStatusResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/{reference}/status")
    public PaymentStatusResponse getStatus(@PathVariable String reference) {
        return PaymentStatusResponse.from(paymentService.getByReference(reference));
    }
}
