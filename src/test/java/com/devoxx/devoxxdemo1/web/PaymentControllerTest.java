package com.devoxx.devoxxdemo1.web;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.devoxx.devoxxdemo1.entity.Payment;
import com.devoxx.devoxxdemo1.entity.PaymentStatus;
import com.devoxx.devoxxdemo1.service.PaymentNotFoundException;
import com.devoxx.devoxxdemo1.service.PaymentService;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

  @Mock PaymentService paymentService;

  MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc =
        MockMvcBuilders.standaloneSetup(new PaymentController(paymentService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void getStatus_returns200_withPaymentDetails() throws Exception {
    Payment payment =
        new Payment(
            "PAY-001", new BigDecimal("125.50"), "EUR", PaymentStatus.COMPLETED, Instant.now());
    given(paymentService.getByReference("PAY-001")).willReturn(payment);

    mockMvc
        .perform(get("/api/payments/PAY-001/status"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.reference").value("PAY-001"))
        .andExpect(jsonPath("$.status").value("COMPLETED"))
        .andExpect(jsonPath("$.currency").value("EUR"));
  }

  @Test
  void getStatus_returns404_whenPaymentNotFound() throws Exception {
    given(paymentService.getByReference("PAY-UNKNOWN"))
        .willThrow(new PaymentNotFoundException("PAY-UNKNOWN"));

    mockMvc
        .perform(get("/api/payments/PAY-UNKNOWN/status"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404));
  }
}
