package com.devoxx.devoxxdemo1.repository;

import com.devoxx.devoxxdemo1.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByReference(String reference);
}
