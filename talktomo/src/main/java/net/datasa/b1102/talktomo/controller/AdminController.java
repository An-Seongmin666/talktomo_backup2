package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.TutorApplicationDTO;
import net.datasa.b1102.talktomo.domain.dto.TutorUpdateRequestViewDTO;
import net.datasa.b1102.talktomo.service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping(PathConstants.ADMIN_BASE) // "/admin"
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping
    public String dashboard(Model model) {
        // [수정] 신규 신청과 수정 요청 목록을 별도로 가져옵니다.
        List<TutorApplicationDTO> applications = adminService.getNewTutorApplications();
        List<TutorApplicationDTO> editRequests = adminService.getPendingEditRequests();

        model.addAttribute("applications", applications);
        model.addAttribute("editRequests", editRequests); // 수정 요청 목록 추가
        return "main";
    }

    @GetMapping("/tutor-applications/{tutorId}")
    public String showTutorApplicationDetail(@PathVariable String tutorId, Model model) {
        TutorApplicationDTO application = adminService.getTutorApplicationDetail(tutorId);
        model.addAttribute("app", application);
        return "main";
    }

    @PostMapping("/tutor-applications/{tutorId}/approve")
    public String approveTutor(@PathVariable String tutorId, RedirectAttributes redirectAttributes) {
        adminService.approveTutorApplication(tutorId);
        redirectAttributes.addFlashAttribute("successMessage", tutorId + " 님의 요청을 승인했습니다.");
        return "redirect:" + PathConstants.ADMIN_BASE;
    }

    /**
     * [수정] '신규' 튜터 신청을 '거절' 처리합니다. (기존 로직 유지)
     */
    @PostMapping("/tutor-applications/{tutorId}/reject")
    public String rejectNewTutor(@PathVariable String tutorId, RedirectAttributes redirectAttributes) {
        adminService.rejectNewTutorApplication(tutorId);
        redirectAttributes.addFlashAttribute("warningMessage", tutorId + " 님의 튜터 신청을 거절하고 관련 데이터를 삭제했습니다.");
        return "redirect:" + PathConstants.ADMIN_BASE;
    }

    /**
     * ✅ [추가] '정보 수정' 요청을 '거절' 처리하는 새로운 메소드
     */
    @PostMapping("/tutor-edits/{tutorId}/reject")
    public String rejectTutorEdit(@PathVariable String tutorId, RedirectAttributes redirectAttributes) {
        adminService.rejectTutorEditRequest(tutorId);
        redirectAttributes.addFlashAttribute("warningMessage", tutorId + " 님의 정보 수정 요청을 거절했습니다.");
        return "redirect:" + PathConstants.ADMIN_BASE;
    }

    /**
     * ✅ [추가] 정보 수정 요청 상세 보기 데이터를 JSON으로 반환하는 API
     */
    @GetMapping("/tutor-edits/{tutorId}/details")
    @ResponseBody // 페이지가 아닌 데이터(JSON)를 반환
    public ResponseEntity<TutorUpdateRequestViewDTO> getTutorUpdateRequestDetails(@PathVariable String tutorId) {
        TutorUpdateRequestViewDTO details = adminService.getTutorUpdateRequestDetails(tutorId);
        return ResponseEntity.ok(details);
    }
}