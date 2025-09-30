package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.UserProfileDTO;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.service.MemberService;
import net.datasa.b1102.talktomo.service.ScheduleService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class ChatController {

    private final MemberService memberService;
    private final ScheduleService scheduleService;
    /**
     * 화상통화 페이지로 이동
     * @return rtcChat.html 템플릿
     */
    @PostMapping(PathConstants.RTC_CHAT)
    public String videoCall(@RequestParam Long slotId, @RequestParam LocalDateTime lessonTime, Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // 로그인한 사용자인지 확인
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            String id = auth.getName();

            UserProfileDTO userProfile = memberService.getUserProfile(id);
            model.addAttribute("user", userProfile); // 사용자 ID를 모델에 추가
            model.addAttribute("slotId", slotId); // slotId를 모델에 추가
            model.addAttribute("lessonTime", lessonTime); // lessonTime를 모델에 추가
        }

        return "rtcChat"; // rtcChat.html 템플릿을 반환
    }

    /**
     * 화상통화 종료 후 처리
     */
    @PostMapping("/endCall")
    public void endCall(@RequestBody Map<String, Integer> data) {

        Integer slotId = data.get("slotId");

        // slotId를 이용해 수업 상태를 'completed'로 변경
        scheduleService.changeScheduleState(slotId, "completed");
    }
}
