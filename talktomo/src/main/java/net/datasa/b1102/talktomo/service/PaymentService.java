package net.datasa.b1102.talktomo.service;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.entity.ScheduleSlotEntity;
import net.datasa.b1102.talktomo.repository.ScheduleSlotRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class PaymentService {

    private final ScheduleSlotRepository scheduleSlotRepository;
    private final ScheduleService scheduleService;

    @Value("${stripe.api.secret-key}")
    private String stripeSecretKey;

    public PaymentService(ScheduleSlotRepository scheduleSlotRepository, @Lazy ScheduleService scheduleService) {
        this.scheduleSlotRepository = scheduleSlotRepository;
        this.scheduleService = scheduleService;
    }

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeSecretKey;
    }

    // 결제 의향(Payment Intent) 생성 로직
    @Transactional
    public String createPaymentIntent(List<Integer> slotIds, String studentId) {
        if (slotIds == null || slotIds.isEmpty()) {
            throw new RuntimeException("수업 정보가 없습니다.");
        }

        List<ScheduleSlotEntity> slots = scheduleSlotRepository.findAllById(slotIds);
        if (slots.size() != slotIds.size()) {
            throw new RuntimeException("유효하지 않은 수업 정보가 포함되어 있습니다.");
        }

        // [수정] 첫 번째 슬롯의 튜터 정보와 수업료를 기준으로 총액 계산
        Integer budget = slots.get(0).getTutor().getTutor().getBudget();
        if (budget == null || budget <= 0) {
            throw new RuntimeException("유효하지 않은 수업료입니다.");
        }
        long totalAmount = (long) budget * slots.size();
        String tutorId = slots.get(0).getTutor().getUserId();

        // [수정] 여러 slotId를 쉼표로 구분된 문자열로 만들어 메타데이터에 저장
        String slotIdsString = slotIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        try {
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(totalAmount)
                    .setCurrency("krw")
                    .putMetadata("slotIds", slotIdsString) // slotId -> slotIds
                    .putMetadata("studentId", studentId)
                    .putMetadata("tutorId", tutorId)
                    .build();

            PaymentIntent paymentIntent = PaymentIntent.create(params);
            return paymentIntent.getClientSecret();
        } catch (StripeException e) {
            log.error("Stripe 결제 생성 실패: ", e);
            throw new RuntimeException("Stripe 결제 생성에 실패했습니다.");
        }
    }

    /**
     * [병합 수정] 결제 검증 및 수업 생성 메소드에 학생 메시지를 파라미터로 추가합니다.
     */
    @Transactional
    public void confirmPaymentAndCreateSchedule(String paymentIntentId, String studentId, String message) throws StripeException {
        PaymentIntent paymentIntent = PaymentIntent.retrieve(paymentIntentId);

        if (!"succeeded".equals(paymentIntent.getStatus())) {
            throw new RuntimeException("결제가 완료되지 않았습니다. 상태: " + paymentIntent.getStatus());
        }

        if (!studentId.equals(paymentIntent.getMetadata().get("studentId"))) {
            throw new SecurityException("결제 정보와 사용자 정보가 일치하지 않습니다.");
        }

        // [수정] 메타데이터에서 쉼표로 구분된 ID 문자열을 가져와 리스트로 변환
        String slotIdsString = paymentIntent.getMetadata().get("slotIds");
        List<Integer> slotIds = Arrays.stream(slotIdsString.split(","))
                .map(Integer::parseInt)
                .collect(Collectors.toList());

        log.info("결제 검증 완료. {}개의 수업 생성을 시작합니다.", slotIds.size());

        // [수정] 각 slotId에 대해 수업 생성 메소드 호출
        for (Integer slotId : slotIds) {
            scheduleService.createScheduleAfterPayment(slotId, studentId, message, paymentIntent.getId());
        }
    }

    /**
     * Stripe 결제를 환불하는 메서드
     * @param paymentIntentId 환불할 결제의 Payment Intent ID
     * @throws StripeException Stripe API 오류 발생 시
     */
    public void refundPayment(String paymentIntentId) throws StripeException {
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            log.warn("PaymentIntent ID가 없어 환불을 진행할 수 없습니다.");
            return;
        }
        RefundCreateParams params = RefundCreateParams.builder()
                .setPaymentIntent(paymentIntentId)
                .build();

        Refund.create(params);
        log.info("Stripe 환불이 완료되었습니다. PaymentIntent ID: {}", paymentIntentId);
    }
}

