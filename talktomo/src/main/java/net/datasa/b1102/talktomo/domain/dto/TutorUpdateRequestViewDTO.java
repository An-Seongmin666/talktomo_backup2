package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// 관리자 상세 보기 전용 DTO
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TutorUpdateRequestViewDTO {

    // 변경 전 원본 프로필 정보
    private TutorApplicationDTO originalProfile;

    // 튜터가 수정을 요청한 정보
    private TutorApplicationDTO requestedChanges;

    // 비밀번호 변경 정보
    private boolean passwordChangeRequested;
}