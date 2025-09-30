package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.AlarmDTO;
import net.datasa.b1102.talktomo.domain.entity.AlarmEntity;
import net.datasa.b1102.talktomo.security.AuthenticatedUser;
import net.datasa.b1102.talktomo.service.AlarmService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class AlarmController {

    private final AlarmService alarmService;

    /**
     * 로그인한 사용자가 SSE를 통해 알람을 구독합니다.
     * @param user 현재 로그인한 사용자 정보
     * @return 생성된 SseEmitter 객체
     */
    @GetMapping(value = PathConstants.SUBSCRIBE, produces = "text/event-stream")
    @ResponseBody
    public SseEmitter subscribe(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) {
            return null; // 비로그인 사용자는 구독 불가
        }
        return alarmService.subscribe(user.getId());
    }

    /**
     * 로그인 시 부재중 알람을 DTO 리스트 형태로 가져오는 경로
     */
    @GetMapping(PathConstants.ALARMS_UNREAD)
    @ResponseBody
    public ResponseEntity<List<AlarmDTO>> getUnreadAlarms(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) {
            return ResponseEntity.status(401).build(); // 비로그인 시 권한 없음
        }
        List<AlarmDTO> alarms = alarmService.getUnreadAlarmsAndMarkAsRead(user.getId());
        return ResponseEntity.ok(alarms);
    }

    /**
     * 알람 기록 페이지 요청을 처리하는 메소드
     */
    @GetMapping(PathConstants.ALARMS)
    public String showAlarmHistory(Model model, @AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) {
            return "redirect:/login";
        }
        List<AlarmEntity> alarms = alarmService.getAllAlarms(user.getId());
        model.addAttribute("alarms", alarms);
        return "alarm_history";
    }

    /**
     * ✅ [신규] 알람을 '읽음'으로 처리하고, 알람에 저장된 원래 URL로 리디렉션합니다.
     */
    @GetMapping(PathConstants.ALARM_READ_REDIRECT)
    public String readAlarmAndRedirect(@PathVariable("alarmId") Integer alarmId) {
        String destinationUrl = alarmService.markAsReadAndGetUrl(alarmId);
        return "redirect:" + destinationUrl;
    }
}