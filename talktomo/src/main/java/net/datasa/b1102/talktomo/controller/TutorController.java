package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.ReviewDTO;
import net.datasa.b1102.talktomo.domain.dto.ScheduleSlotDTO;
import net.datasa.b1102.talktomo.domain.dto.StudentDemographicsDTO;
import net.datasa.b1102.talktomo.domain.dto.UserProfileDTO;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.UserRepository;
import net.datasa.b1102.talktomo.service.MemberService;
import net.datasa.b1102.talktomo.service.ReviewService;
import net.datasa.b1102.talktomo.service.ScheduleSlotService;
import net.datasa.b1102.talktomo.service.TutorService;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class TutorController {

    private final TutorService tutorService;
    private final ScheduleSlotService scheduleSlotService;
    private final MemberService memberService;
    private final UserRepository userRepository;
    private final ReviewService reviewService;

    // 0924asm application.properties에서 Stripe 키를 주입
    @Value("${stripe.api.publishable-key}")
    private String stripePublishableKey;

    @GetMapping("/profile/{tutorId}")
    public String showTutorProfile(@PathVariable("tutorId") String tutorId, Model model, @AuthenticationPrincipal UserDetails userDetails) {
        String currentUserId = (userDetails != null) ? userDetails.getUsername() : null;
        Map<String, Object> profileData = tutorService.getTutorProfileData(tutorId, currentUserId);

        model.addAllAttributes(profileData);

        // ▼▼▼▼▼ [추가된 코드] 리뷰 정보를 조회하여 Model에 추가 ▼▼▼▼▼
        List<ReviewDTO> reviews = reviewService.getReviewsForTutor(tutorId);
        double averageRating = reviewService.getAverageRatingForTutor(tutorId);

        model.addAttribute("reviews", reviews);
        model.addAttribute("reviewCount", (long) reviews.size());
        model.addAttribute("averageRating", averageRating);
        // ▲▲▲▲▲ [추가된 코드 끝] ▲▲▲▲▲

        if (userDetails != null) {
//            UserProfileDTO userProfile = memberService.getUserProfile(userDetails.getUsername());
//            model.addAttribute("userProfile", userProfile);
            model.addAttribute("currentUserId", userDetails.getUsername());
            // 병합용
            // DB에서 로그인한 유저의 전체 정보를 찾아 UserEntity 객체로 가져옵니다.
            UserEntity loginStudent = userRepository.findById(userDetails.getUsername())
                    .orElse(null);
            // "loginStudent" 라는 이름으로 모델에 추가합니다.
            model.addAttribute("loginStudent", loginStudent);
            // 병합용
        }

        // [추가] 현재 로그인한 사용자가 프로필의 주인인지 확인하는 boolean 값을 모델에 추가
        boolean isProfileOwner = tutorId.equals(currentUserId);
        model.addAttribute("isProfileOwner", isProfileOwner);

        // 0924asm 모델에 Stripe Publishable Key를 추가
        model.addAttribute("stripePublishableKey", stripePublishableKey);

        return "tutor_profile";
    }

    /**
     * 튜터의 수업 가능 시간 관리 페이지를 위한 매핑 메소드
     */
    @GetMapping("tutor/schedule")
    public String scheduleManagementPage(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        String tutorId = userDetails.getUsername();
        // JavaScript에서 사용할 수 있도록 튜터의 모든 스케줄 정보를 조회하여 모델에 추가합니다.(차후 추가)
//        List<ScheduleSlotDTO> allScheduledEvents = scheduleSlotService.getAllTutorSlots(tutorId);
//        model.addAttribute("allScheduledEvents", allScheduledEvents);

        return "scheduleManagement";
    }

    /**
     * [추가] 특정 튜터의 학생층 통계 데이터를 JSON으로 반환하는 API
     * @param tutorId 통계를 조회할 튜터의 ID
     * @return 학생층 통계 DTO를 담은 ResponseEntity
     */
    @GetMapping("/api/tutors/{tutorId}/demographics")
    @ResponseBody // HTML 뷰가 아닌 JSON 데이터를 반환
    public ResponseEntity<StudentDemographicsDTO> getTutorStudentDemographics(@PathVariable("tutorId") String tutorId) {
        StudentDemographicsDTO demographics = tutorService.getStudentDemographics(tutorId);
        return ResponseEntity.ok(demographics);
    }
}