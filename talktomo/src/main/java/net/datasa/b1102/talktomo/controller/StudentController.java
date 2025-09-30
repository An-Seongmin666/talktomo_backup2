package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.StudentProfileModalDTO;
import net.datasa.b1102.talktomo.security.AuthenticatedUser;
import net.datasa.b1102.talktomo.service.StudentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    /**
     * [추가] 튜터가 학생 프로필 모달을 보기 위해 호출하는 API
     */
    @GetMapping("/api/student/{studentId}/profile")
    public ResponseEntity<StudentProfileModalDTO> getStudentProfileForModal(
            @PathVariable("studentId") String studentId,
            @AuthenticationPrincipal AuthenticatedUser user) {

        if (user == null || !"tutor".equals(user.getUserRole())) {
            return ResponseEntity.status(403).build(); // 튜터만 접근 가능
        }
        String tutorId = user.getId();
        StudentProfileModalDTO studentProfile = studentService.getStudentProfileForModal(studentId, tutorId);
        return ResponseEntity.ok(studentProfile);
    }
}