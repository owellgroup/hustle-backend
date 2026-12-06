package com.hustle.repository;

import com.hustle.model.TopicProgress;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TopicProgressRepository extends JpaRepository<TopicProgress, UUID> {
  @Query("select p.topic.id from TopicProgress p where p.user.id = :userId")
  Set<UUID> findTopicIdsByUserId(UUID userId);

  Optional<TopicProgress> findByUser_IdAndTopic_Id(UUID userId, UUID topicId);
}
