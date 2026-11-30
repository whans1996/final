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

    public StudyService(StudyRepository studyRepository) {
        this.studyRepository = studyRepository;
    }

    public List<StudyResponse> list(String category) {
        List<Study> studies = category == null || category.isBlank()
                ? studyRepository.findAllByOrderByCreatedAtDesc()
                : studyRepository.findByCategoryOrderByCreatedAtDesc(category);
        return studies.stream().map(StudyResponse::from).toList();
    }

    public StudyResponse get(Long id) {
        return StudyResponse.from(find(id));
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
        studyRepository.delete(findOwned(id, userId));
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
}
