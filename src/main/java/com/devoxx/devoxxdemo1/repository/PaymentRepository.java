package com.devoxx.devoxxdemo1.repository;

import com.devoxx.devoxxdemo1.entity.Payment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

  Optional<Payment> findByReference(String reference);
}
