package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.service.MailService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * ✅ [신규] 모든 컨트롤러에 공통적으로 적용될 로직을 처리하는 클래스
 * 이 클래스 덕분에 어떤 페이지를 요청하든 항상 최신 '안 읽은 쪽지 개수'가 view로 전달됩니다.
 */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalControllerAdvice {

    private final MailService mailService;

    /**
     * 현재 로그인한 사용자의 안 읽은 쪽지 개수를 조회하여 모든 모델에 'unreadMailCount'라는 이름으로 추가합니다.
     * @param userDetails 현재 인증된 사용자 정보
     * @return 안 읽은 쪽지 개수
     */
    @ModelAttribute("unreadMailCount")
    public long getUnreadMailCount(@AuthenticationPrincipal UserDetails userDetails) {
        // 로그인 상태일 때만 개수를 조회합니다.
        if (userDetails != null) {
            return mailService.getUnreadMailCount(userDetails.getUsername());
        }
        // 비로그인 상태면 0을 반환합니다.
        return 0L;
    }
}