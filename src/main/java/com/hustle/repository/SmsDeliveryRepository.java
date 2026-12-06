package com.hustle.repository;

import com.hustle.model.SmsDelivery;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SmsDeliveryRepository extends JpaRepository<SmsDelivery, UUID> {
  java.util.List<SmsDelivery> findTop100ByOrderByCreatedAtDesc();
}
