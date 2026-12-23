package com.studymate.study;

import com.studymate.study.dto.StudyRequest;
import com.studymate.study.dto.StudyResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class StudyService {

    private final StudyRepository studyRepository;
    private final StudyMemberRepository studyMemberRepository;

    public StudyService(StudyRepository studyRepository, StudyMemberRepository studyMemberRepository) {
        this.studyRepository = studyRepository;
        this.studyMemberRepository = studyMemberRepository;
    }

    public List<StudyResponse> list(String category) {
        List<Study> studies = category == null || category.isBlank()
                ? studyRepository.findAllByOrderByCreatedAtDesc()
                : studyRepository.findByCategoryOrderByCreatedAtDesc(category);
        return studies.stream().map(this::toResponse).toList();
    }

    public StudyResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public Long create(StudyRequest request, Long userId) {
        Study study = new Study(
                request.title(), request.description(), request.category(), request.maxMembers(), userId);
        return studyRepository.save(study).getId();
    }

    @Transactional
    public void update(Long id, StudyRequest request, Long userId) {
        Study study = findOwned(id, userId);
        study.update(request.title(), request.description(), request.category(), request.maxMembers());
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Study study = findOwned(id, userId);
        studyMemberRepository.deleteByStudyId(study.getId());
        studyRepository.delete(study);
    }

    /** 모집자는 이미 멤버로 센다 (정원에 모집자 1명이 들어 있다). */
    @Transactional
    public void join(Long id, Long userId) {
        Study study = find(id);
        if (study.isClosed()) {
            throw conflict("모집이 마감된 스터디입니다.");
        }
        if (study.isLeader(userId)) {
            throw conflict("모집자는 참여 신청을 할 수 없습니다.");
        }
        if (studyMemberRepository.existsByStudyIdAndUserId(id, userId)) {
            throw conflict("이미 참여 신청을 했습니다.");
        }
        if (memberCount(study) >= study.getMaxMembers()) {
            throw conflict("정원이 찼습니다.");
        }
        studyMemberRepository.save(new StudyMember(id, userId));
    }

    @Transactional
    public void close(Long id, Long userId) {
        findOwned(id, userId).close();
    }

    private StudyResponse toResponse(Study study) {
        return StudyResponse.from(study, memberCount(study));
    }

    private long memberCount(Study study) {
        return studyMemberRepository.countByStudyId(study.getId()) + 1;
    }

    private Study find(Long id) {
        return studyRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "스터디를 찾을 수 없습니다."));
    }

    private Study findOwned(Long id, Long userId) {
        Study study = find(id);
        if (!study.isLeader(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "모집자만 할 수 있습니다.");
        }
        return study;
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
