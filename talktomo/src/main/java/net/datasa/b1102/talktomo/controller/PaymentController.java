package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.PaymentRequestDTO;
import net.datasa.b1102.talktomo.security.AuthenticatedUser;
import net.datasa.b1102.talktomo.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    // 1. 클라이언트로부터 결제 생성 요청을 받을 엔드포인트
    @PostMapping("/create-intent")
    public Map<String, String> createPaymentIntent(@RequestBody PaymentRequestDTO requestDTO, @AuthenticationPrincipal AuthenticatedUser user) {
        String studentId = user.getId();
        // [수정] 단일 ID 대신 ID 리스트를 서비스로 전달
        String clientSecret = paymentService.createPaymentIntent(requestDTO.getSlotIds(), studentId);
        return Map.of("clientSecret", clientSecret);
    }

    /**
     * 결제 후 클라이언트가 호출하는 확인 엔드포인트
     */
    @PostMapping("/confirm-payment")
    public ResponseEntity<?> confirmPayment(@RequestBody Map<String, String> data, @AuthenticationPrincipal AuthenticatedUser user) {
        try {
            String paymentIntentId = data.get("paymentIntentId");
            String studentId = user.getId();
            String message = data.get("fromStudentMessage");

            // 서비스 계층에 결제 검증 및 수업 생성을 위임
            paymentService.confirmPaymentAndCreateSchedule(paymentIntentId, studentId, message);

            return ResponseEntity.ok(Map.of("message", "수업 신청이 성공적으로 완료되었습니다."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}

