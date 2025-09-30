package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.ReviewDTO;
import net.datasa.b1102.talktomo.domain.entity.ReviewEntity;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.domain.entity.TutorEntity;
import net.datasa.b1102.talktomo.repository.ReviewRepository;
import net.datasa.b1102.talktomo.repository.ScheduleRepository;
import net.datasa.b1102.talktomo.repository.TutorRepository;
import net.datasa.b1102.talktomo.service.ReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

@Controller
@RequestMapping(PathConstants.REVIEW_BASE) // "/review"
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final ScheduleRepository scheduleRepository;
    private final ReviewRepository reviewRepository;
    private final TutorRepository tutorRepository;

    @GetMapping(PathConstants.REVIEW_WRITE)
    public String showReviewPage(@PathVariable("slotId") Integer slotId, Model model, @AuthenticationPrincipal UserDetails userDetails, RedirectAttributes redirectAttributes) {

        String currentUserId = userDetails.getUsername();
        boolean isCurrentUserStudent = userDetails.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("student"));

        // ✅ [수정] 리뷰 작성 가능 여부를 더 상세하게 확인합니다.
        Optional<ReviewEntity> existingReviewOpt = reviewRepository.findById(slotId);
        if (existingReviewOpt.isPresent()) {
            ReviewEntity existingReview = existingReviewOpt.get();
            // 현재 사용자가 학생인데, 학생 리뷰(comment)가 이미 있다면 차단합니다.
            if (isCurrentUserStudent && existingReview.getComment() != null && !existingReview.getComment().isBlank()) {
                redirectAttributes.addFlashAttribute("errorMessage", "이미 리뷰를 작성한 수업입니다.");
                //경로 수정(2025.09.25 정진영)
                return "redirect:/";
            }
            // 현재 사용자가 튜터인데, 튜터 피드백(feedback)이 이미 있다면 차단합니다.
            if (!isCurrentUserStudent && existingReview.getFeedback() != null && !existingReview.getFeedback().isBlank()) {
                redirectAttributes.addFlashAttribute("errorMessage", "이미 피드백을 작성한 수업입니다.");
                return "redirect:/"; // 튜터 대시보드 등으로 리디렉션
            }
        }

        ScheduleEntity schedule = scheduleRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 수업입니다. ID: " + slotId));


        // ✅ [수정] 리뷰/피드백 작성 기간(7일)을 '수업 시작 시간' 기준으로 확인합니다.
        LocalDateTime lessonStartTime = schedule.getScheduleSlot().getLessonTime();
        // ▼▼▼▼▼ [이 부분을 수정합니다] ▼▼▼▼▼
        // .toLocalDate()를 추가하여 시간 정보를 제외하고 '날짜'만으로 비교합니다.
        if (LocalDate.now().isAfter(lessonStartTime.toLocalDate().plusDays(7))) {
        // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲
            redirectAttributes.addFlashAttribute("errorMessage", "리뷰 작성 기간(수업 시작 후 7일)이 지났습니다.");
            // 학생이면 튜터 프로필로, 튜터면 메인 페이지로 리디렉션
            if (isCurrentUserStudent) {
                String tutorId = schedule.getScheduleSlot().getTutor().getUserId();
                // 경로 수정(2025.09.25 정진영)
                return "redirect:/";
            } else {
                return "redirect:/";
            }
        }

        // ▼▼▼▼▼ [수정/추가] 평점만 등록되었는지 확인하는 로직 추가 ▼▼▼▼▼
        boolean isRatingSubmitted = false; // 기본값은 false
        Optional<ReviewEntity> reviewOpt = reviewRepository.findById(slotId);
        if (reviewOpt.isPresent() && reviewOpt.get().getTutorRating() != null) {
            // 리뷰가 존재하고, 튜터 평점이 이미 있다면 isRatingSubmitted를 true로 설정
            isRatingSubmitted = true;
        }
        model.addAttribute("isRatingSubmitted", isRatingSubmitted);
        // ▲▲▲▲▲ [추가된 로직 끝] ▲▲▲▲▲

        String userRoleForReview = "";

        if (currentUserId.equals(schedule.getStudent().getUserId())) {
            userRoleForReview = "student";
        } else if (currentUserId.equals(schedule.getScheduleSlot().getTutor().getUserId())) {
            userRoleForReview = "tutor";
        } else {
            throw new SecurityException("이 페이지에 접근할 권한이 없습니다.");
        }

        // [수정] tutorDetails 조회 로직을 하나로 통합합니다.
        TutorEntity tutorDetails = tutorRepository.findById(schedule.getScheduleSlot().getTutor().getUserId())
                .orElseThrow(() -> new IllegalArgumentException("튜터 정보를 찾을 수 없습니다."));
        model.addAttribute("tutorDetails", tutorDetails);

        ReviewDTO reviewDTO = new ReviewDTO();
        reviewDTO.setSlotId(slotId);

        model.addAttribute("reviewDTO", reviewDTO);
        model.addAttribute("schedule", schedule);
        model.addAttribute("userRoleForReview", userRoleForReview);
        model.addAttribute("isEditing", false);

        return "review_form";
    }

    // (이하 다른 메소드들은 수정 없이 그대로 유지됩니다.)
    @GetMapping(PathConstants.REVIEW_EDIT)
    public String showEditPage(@PathVariable("slotId") Integer slotId, Model model, @AuthenticationPrincipal UserDetails userDetails) {
        ReviewEntity review = reviewRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 리뷰입니다. ID: " + slotId));
        if (!review.getStudent().getUserId().equals(userDetails.getUsername())) {
            throw new SecurityException("리뷰를 수정할 권한이 없습니다.");
        }

        // ▼▼▼▼▼ [이 부분을 추가했습니다] ▼▼▼▼▼
        // 수정 페이지에서도 이미지 표시를 위해 tutorDetails를 조회하여 모델에 추가합니다.
        TutorEntity tutorDetails = tutorRepository.findById(review.getTutor().getUserId())
                .orElseThrow(() -> new IllegalArgumentException("튜터 정보를 찾을 수 없습니다."));
        model.addAttribute("tutorDetails", tutorDetails);
        // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲

        ReviewDTO reviewDTO = ReviewDTO.builder()
                .slotId(review.getSlotId()).tutorRating(review.getTutorRating()).comment(review.getComment()).build();
        model.addAttribute("reviewDTO", reviewDTO);
        model.addAttribute("schedule", review.getScheduleEntity());
        model.addAttribute("userRoleForReview", "student");
        model.addAttribute("isEditing", true);
        return "review_form";
    }

    @PostMapping(PathConstants.REVIEW_DELETE)
    public String deleteReview(@PathVariable("slotId") Integer slotId, @AuthenticationPrincipal UserDetails userDetails, RedirectAttributes redirectAttributes) {
        ReviewEntity review = reviewRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 리뷰입니다. ID: " + slotId));
        String tutorId = review.getTutor().getUserId();
        reviewService.deleteStudentReview(slotId, userDetails.getUsername());
        redirectAttributes.addFlashAttribute("successMessage", "리뷰가 삭제되었습니다.");
        // 경로 수정(2025.09.25 정진영)
        return "redirect:/";
    }

    @PostMapping("/submit/rating")
    @ResponseBody
    public ResponseEntity<String> submitStudentRatingOnly(@RequestBody ReviewDTO reviewDTO, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            reviewService.submitStudentRatingOnly(reviewDTO, userDetails.getUsername());
            return ResponseEntity.ok("평점이 등록되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("평점 등록에 실패했습니다: " + e.getMessage());
        }
    }

    @PostMapping(PathConstants.REVIEW_SUBMIT_STUDENT)
    public String submitStudentReview(@ModelAttribute ReviewDTO reviewDTO, @AuthenticationPrincipal UserDetails userDetails, RedirectAttributes redirectAttributes) {
        ScheduleEntity schedule = scheduleRepository.findById(reviewDTO.getSlotId())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 수업 ID입니다: " + reviewDTO.getSlotId()));
        String tutorId = schedule.getScheduleSlot().getTutor().getUserId();
        reviewService.submitStudentReview(reviewDTO, userDetails.getUsername());
        redirectAttributes.addFlashAttribute("successMessage", "평가 및 리뷰가 성공적으로 제출되었습니다.");
        // 튜터 프로필 경로 수정(2025.09.25 정진영)
        return "redirect:/";
    }

    @PostMapping(PathConstants.REVIEW_SUBMIT_TUTOR)
    public String submitTutorFeedback(ReviewDTO reviewDTO, @AuthenticationPrincipal UserDetails userDetails, RedirectAttributes redirectAttributes) {
        reviewService.submitTutorFeedback(reviewDTO, userDetails.getUsername());
        redirectAttributes.addFlashAttribute("successMessage", "학생 평가 및 피드백이 성공적으로 제출되었습니다.");
        return "redirect:/";
    }
}

