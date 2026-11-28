package com.serpentsfeast.backend.repository;

import com.serpentsfeast.backend.model.Score;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ScoreRepository extends JpaRepository<Score, UUID> {

    List<Score> findByPointGreaterThan(Integer minValue);

    List<Score> findAllByOrderByCreatedAtDesc();

    List<Score> findByPlayerNameIgnoreCaseOrderByPointDesc(String playerName);

    @Query("SELECT s FROM Score s LEFT JOIN FETCH s.account ORDER BY s.point DESC, s.createdAt ASC")
    List<Score> findAllWithAccountOrderByPointDescCreatedAtAsc();

    @Query("SELECT s FROM Score s ORDER BY s.point DESC, s.createdAt ASC")
    List<Score> findTopScores(Pageable pageable);
}
