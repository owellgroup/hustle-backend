package com.hustle.repository;

import com.hustle.model.ForexSignal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ForexSignalRepository extends JpaRepository<ForexSignal, UUID> {
  List<ForexSignal> findTop200ByOrderByCreatedAtDesc();
}
