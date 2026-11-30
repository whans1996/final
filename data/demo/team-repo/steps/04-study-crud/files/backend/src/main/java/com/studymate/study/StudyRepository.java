package com.studymate.study;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyRepository extends JpaRepository<Study, Long> {

    List<Study> findAllByOrderByCreatedAtDesc();

    List<Study> findByCategoryOrderByCreatedAtDesc(String category);
}
