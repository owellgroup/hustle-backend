package com.hustle.repository;

import com.hustle.model.PaymentProof;
import com.hustle.model.ProofPurpose;
import com.hustle.model.ProofStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentProofRepository extends JpaRepository<PaymentProof, UUID> {
  List<PaymentProof> findByUser_IdOrderByCreatedAtDesc(UUID userId);

  Page<PaymentProof> findByStatusOrderByCreatedAtDesc(ProofStatus status, Pageable pageable);

  Page<PaymentProof> findAllByOrderByCreatedAtDesc(Pageable pageable);

  boolean existsByUser_IdAndCourse_IdAndPurposeAndStatus(UUID userId, UUID courseId, ProofPurpose purpose, ProofStatus status);

  boolean existsByCourse_Id(UUID courseId);

  long countByStatus(ProofStatus status);

  @Query("""
      select case when count(p) > 0 then true else false end
      from PaymentProof p
      where p.user.id = :userId
        and p.purpose = com.hustle.model.ProofPurpose.SIGNAL
        and p.status = com.hustle.model.ProofStatus.APPROVED
        and (p.accessUntil is null or p.accessUntil > :now)
      """)
  boolean hasActiveSignal(@Param("userId") UUID userId, @Param("now") Instant now);

  @Query("""
      select count(distinct p.user.id)
      from PaymentProof p
      where p.purpose = com.hustle.model.ProofPurpose.SIGNAL
        and p.status = com.hustle.model.ProofStatus.APPROVED
        and (p.accessUntil is null or p.accessUntil > :now)
      """)
  long countActiveSignalMembers(@Param("now") Instant now);

  @Query("""
      select distinct p.user
      from PaymentProof p
      where p.purpose = com.hustle.model.ProofPurpose.SIGNAL
        and p.status = com.hustle.model.ProofStatus.APPROVED
        and (p.accessUntil is null or p.accessUntil > :now)
        and p.user.phone is not null
      """)
  List<com.hustle.model.UserAccount> activeSignalMembers(@Param("now") Instant now);
}
