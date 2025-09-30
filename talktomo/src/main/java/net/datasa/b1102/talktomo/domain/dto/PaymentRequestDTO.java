package net.datasa.b1102.talktomo.domain.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class PaymentRequestDTO {
    private List<Integer> slotIds;
}
