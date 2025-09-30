package net.datasa.b1102.talktomo.domain.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentSummaryDTO {
    private long totalAmount;
    private long thisMonthAmount;
}

