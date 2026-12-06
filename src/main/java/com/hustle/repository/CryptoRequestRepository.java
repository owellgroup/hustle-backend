package com.hustle.repository;

import com.hustle.model.CryptoRequest;
import com.hustle.model.RequestStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CryptoRequestRepository extends JpaRepository<CryptoRequest, UUID> {
  List<CryptoRequest> findTop300ByOrderByCreatedAtDesc();
  List<CryptoRequest> findByUser_IdOrderByCreatedAtDesc(UUID userId);
  long countByStatus(RequestStatus status);
}
