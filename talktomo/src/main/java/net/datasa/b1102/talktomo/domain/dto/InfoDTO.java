package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 검색용 회원 정보 DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InfoDTO {
    private String userId;          // 회원 Id
    private String codeGroup;       // 코드 그룹
    private String codeDetail;      // 코드 상세
}
