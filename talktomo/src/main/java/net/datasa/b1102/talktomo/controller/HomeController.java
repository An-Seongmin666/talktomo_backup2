package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.BlackListDTO;
import net.datasa.b1102.talktomo.domain.dto.UserProfileDTO;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.security.AuthenticatedUser;
import net.datasa.b1102.talktomo.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.List;
import org.springframework.context.i18n.LocaleContextHolder;
import java.util.Locale;

/**
 * 첫 화면 (홈페이지) 이동 컨트롤러
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final DashboardService dashboardService;
    private final AdminService adminService;
    private final MemberService memberService;
    private final ScheduleService scheduleService;
    private final ListService listService;
    private final SearchService searchService;

    /**
     * ✅ [로직 수정] 메인 페이지("/") 요청 처리 로직을 명확하고 간결하게 수정합니다.
     * 중복 코드를 제거하고, 로그인 상태에 따라 올바른 데이터를 모델에 담도록 변경합니다.
     */
    @GetMapping(PathConstants.BASE)
    public String home(Model model, @AuthenticationPrincipal AuthenticatedUser user) {
        // 1. 비로그인 사용자는 바로 main.html 뷰를 반환합니다.
        if (user == null) {
            Locale currentLocale = LocaleContextHolder.getLocale();
            String targetLanguage = "ko".equals(currentLocale.getLanguage()) ? "JP" : "KR";

            // SearchService의 추천 튜터 검색 기능을 재사용하여 데이터를 가져옵니다.
            model.addAttribute("featuredTutors", searchService.getRecommendedTutors(targetLanguage));

            return "main";
        }

        // 2. 로그인한 사용자의 경우, 먼저 MemberService를 통해 안전한 프로필 정보를 조회합니다.
        UserProfileDTO userProfile = memberService.getUserProfile(user.getId());
        model.addAttribute("userProfile", userProfile); // 조회한 프로필 정보를 모델에 추가 (헤더 등에서 사용)

        // 3. 사용자의 역할(Role)에 따라 필요한 추가 데이터를 모델에 담습니다.
        String role = user.getAuthorities().stream().findFirst().get().getAuthority();
        switch (role) {
            case "student":
                // model.addAttribute("lessonHistory", dashboardService.getStudentLessonHistory(user.getId()));
                // ▼▼▼▼▼ [이 부분만 수정] ▼▼▼▼▼
                // 기존 getStudentLessonHistory 대신 새로운 getStudentLessonHistoryWithReviewStatus를 호출합니다.
                model.addAttribute("lessonHistory", dashboardService.getStudentLessonHistoryWithReviewStatus(user.getId()));
                // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲
                model.addAttribute("upcomingLessons", dashboardService.getApprovedSchedulesForStudent(user.getId()));
                break;
            case "admin":
                model.addAttribute("applications", adminService.getNewTutorApplications());
                model.addAttribute("editRequests", adminService.getPendingEditRequests());
                break;
            case "tutor":
                List<ScheduleEntity> pendingRequests = scheduleService.getPendingSchedulesForTutor(user.getId());
                model.addAttribute("pendingRequests", pendingRequests);
                model.addAttribute("upcomingLessons", dashboardService.getApprovedSchedulesForTutor(user.getId()));

                // ▼▼▼▼▼ [이 코드 한 줄을 추가하세요] ▼▼▼▼▼
                model.addAttribute("lessonHistory", dashboardService.getTutorLessonHistoryWithFeedbackStatus(user.getId()));
                // ▲▲▲▲▲ [추가 완료] ▲▲▲▲▲


                Set<String> blacklistedStudentIds = listService.getBlacklist(user.getId())
                        .stream()
                        .map(BlackListDTO::getBlackUserId)
                        .collect(Collectors.toSet());
                model.addAttribute("blacklistedStudentIds", blacklistedStudentIds);
                break;
        }

        // 4. 최종적으로 main.html 템플릿을 사용하여 화면을 그립니다.
        return "main";
    }

    /**
     * 로그인 페이지로 이동.
     * 이미 로그인한 사용자는 메인 페이지로 리다이렉트합니다.
     */
    @GetMapping(PathConstants.LOG_IN)
    public String loginForm() {
        // 현재 사용자의 인증 정보를 가져옵니다.
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // 사용자가 인증되었고, 익명 사용자가 아닌 경우(즉, 로그인 상태인 경우)
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return "redirect:/"; // 메인 페이지로 리다이렉트
        }

        // 로그인하지 않은 경우, 로그인 페이지를 보여줍니다.
        return "login";
    }


}