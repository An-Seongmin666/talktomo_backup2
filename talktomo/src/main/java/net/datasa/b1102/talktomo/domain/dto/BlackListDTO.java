package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 블랙리스트 학생 저장 DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlackListDTO {
    private String tutorId;           // 튜터 회원 user ID
    private String blackUserId;       // 튜터가 등록한 학생 user ID
}
