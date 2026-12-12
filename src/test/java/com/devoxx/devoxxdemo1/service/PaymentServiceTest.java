package com.devoxx.devoxxdemo1.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.devoxx.devoxxdemo1.entity.Payment;
import com.devoxx.devoxxdemo1.entity.PaymentStatus;
import com.devoxx.devoxxdemo1.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

  @Mock private PaymentRepository paymentRepository;

  @InjectMocks private PaymentService paymentService;

  @Test
  void getByReference_returnsPayment_whenFound() {
    Payment payment =
        new Payment(
            "PAY-001", new BigDecimal("125.50"), "EUR", PaymentStatus.COMPLETED, Instant.now());
    given(paymentRepository.findByReference("PAY-001")).willReturn(Optional.of(payment));

    Payment result = paymentService.getByReference("PAY-001");

    assertThat(result.getReference()).isEqualTo("PAY-001");
    assertThat(result.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
    assertThat(result.getAmount()).isEqualByComparingTo("125.50");
    assertThat(result.getCurrency()).isEqualTo("EUR");
  }

  @Test
  void getByReference_throwsPaymentNotFoundException_whenNotFound() {
    given(paymentRepository.findByReference("PAY-UNKNOWN")).willReturn(Optional.empty());

    assertThatThrownBy(() -> paymentService.getByReference("PAY-UNKNOWN"))
        .isInstanceOf(PaymentNotFoundException.class)
        .hasMessageContaining("PAY-UNKNOWN");
  }
}
