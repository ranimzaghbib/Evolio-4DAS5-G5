package com.evolio.quizservice.repository;

import com.evolio.quizservice.entity.Attempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {
    List<Attempt> findByUserId(Long userId);

    List<Attempt> findByQuizId(Long quizId);

    List<Attempt> findByUserIdAndQuizId(Long userId, Long quizId);

    boolean existsByQuizId(Long quizId);
}
