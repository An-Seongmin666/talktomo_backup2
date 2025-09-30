package net.datasa.b1102.talktomo.service;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Charge;
import com.stripe.model.ChargeCollection;
import com.stripe.model.ChargeSearchResult;
import com.stripe.param.ChargeListParams;
import com.stripe.param.ChargeSearchParams;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.dto.PaymentSummaryDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class StripeService {

    @Value("${stripe.api.secret-key}")
    private String stripeSecretKey;

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeSecretKey;
    }

    public PaymentSummaryDTO getPaymentSummary(String userId, String userRole) {
        try {
            // Stripe 메타데이터에서 조회할 필드 결정 (학생 or 튜터)
            String metadataField = "student".equals(userRole) ? "studentId" : "tutorId";

            // 이번 달의 시작과 끝 타임스탬프 계산
            long startOfMonth = YearMonth.now().atDay(1).atStartOfDay().toEpochSecond(ZoneOffset.UTC);
            long endOfMonth = YearMonth.now().atEndOfMonth().atTime(23, 59, 59).toEpochSecond(ZoneOffset.UTC);

            // 총 금액 계산
            long totalAmount = calculateAmount(metadataField, userId, null);

            // 이번 달 금액 계산
            long thisMonthAmount = calculateAmount(metadataField, userId, new Long[]{startOfMonth, endOfMonth});

            return PaymentSummaryDTO.builder()
                    .totalAmount(totalAmount)
                    .thisMonthAmount(thisMonthAmount)
                    .build();

        } catch (StripeException e) {
            log.error("Stripe 데이터 조회 중 오류 발생 (userId: {}): {}", userId, e.getMessage());
            // 오류 발생 시 0으로 반환하여 페이지 로딩은 계속되도록 처리
            return PaymentSummaryDTO.builder().totalAmount(0).thisMonthAmount(0).build();
        }
    }

    private long calculateAmount(String metadataField, String userId, Long[] dateRange) throws StripeException {
        // 1. StringBuilder를 사용하여 동적으로 검색 쿼리 생성
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append(String.format("metadata['%s']:'%s' AND status:'succeeded'", metadataField, userId));

        // 2. 날짜 범위가 있으면 쿼리에 추가
        if (dateRange != null && dateRange.length == 2) {
            queryBuilder.append(String.format(" AND created>=%d AND created<=%d", dateRange[0], dateRange[1]));
        }

        // 3. ChargeSearchParams를 사용하여 검색 파라미터 구성
        ChargeSearchParams params = ChargeSearchParams.builder()
                .setQuery(queryBuilder.toString())
                .setLimit(100L) // 한 번에 가져올 데이터 수 (최대 100)
                .build();

        ChargeSearchResult charges = Charge.search(params);

        long total = 0;
        // 4. ChargeSearchResult 순회 및 getSucceeded() 조건 제거
        for (Charge charge : charges.autoPagingIterable()) {
            // 쿼리에서 이미 status:'succeeded'로 필터링했으므로, 별도 조건 확인 불필요
            total += charge.getAmount();
        }
        return total;
    }
}

