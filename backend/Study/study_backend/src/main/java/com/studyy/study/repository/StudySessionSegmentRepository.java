package com.studyy.study.repository;

import com.studyy.study.entity.StudySessionSegment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudySessionSegmentRepository
        extends JpaRepository<StudySessionSegment, Long> {

    Optional<StudySessionSegment>
    findFirstBySessionIdAndEndedAtIsNull(Long sessionId);
}