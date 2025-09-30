package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 관심 튜터 저장 DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteListDTO {
    private String studentId;           // 학생 회원 user ID
    private String favoriteTutorId;     // 학생이 등록한 튜터 user ID
}
