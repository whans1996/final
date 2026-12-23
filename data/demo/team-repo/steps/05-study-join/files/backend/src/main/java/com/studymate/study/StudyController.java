package com.studymate.study;

import com.studymate.study.dto.StudyRequest;
import com.studymate.study.dto.StudyResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** principal은 JwtAuthenticationFilter가 넣은 회원 id(Long)다. */
@RestController
@RequestMapping("/api/studies")
public class StudyController {

    private final StudyService studyService;

    public StudyController(StudyService studyService) {
        this.studyService = studyService;
    }

    @GetMapping
    public List<StudyResponse> list(@RequestParam(required = false) String category) {
        return studyService.list(category);
    }

    @GetMapping("/{id}")
    public StudyResponse get(@PathVariable Long id) {
        return studyService.get(id);
    }

    @PostMapping
    public ResponseEntity<Void> create(
            @Valid @RequestBody StudyRequest request, @AuthenticationPrincipal Long userId) {
        Long id = studyService.create(request, userId);
        return ResponseEntity.created(URI.create("/api/studies/" + id)).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(
            @PathVariable Long id, @Valid @RequestBody StudyRequest request, @AuthenticationPrincipal Long userId) {
        studyService.update(id, request, userId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal Long userId) {
        studyService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<Void> join(@PathVariable Long id, @AuthenticationPrincipal Long userId) {
        studyService.join(id, userId);
        return ResponseEntity.status(201).build();
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<Void> close(@PathVariable Long id, @AuthenticationPrincipal Long userId) {
        studyService.close(id, userId);
        return ResponseEntity.noContent().build();
    }
}
