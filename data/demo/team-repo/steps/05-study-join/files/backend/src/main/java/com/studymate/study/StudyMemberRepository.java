package com.studymate.study;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyMemberRepository extends JpaRepository<StudyMember, Long> {

    boolean existsByStudyIdAndUserId(Long studyId, Long userId);

    long countByStudyId(Long studyId);

    void deleteByStudyId(Long studyId);
}
