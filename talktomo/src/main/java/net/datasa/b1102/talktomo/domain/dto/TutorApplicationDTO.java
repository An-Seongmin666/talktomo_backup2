package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TutorApplicationDTO {
    // UserEntity 정보
    private String userId;
    private String name;
    private String email;
    private LocalDateTime joinTime;

    // TutorEntity 정보
    private String introduction;
    private String language;
    private boolean languageAvailable;
    private String approval;

    // ✅ [추가] 수업료 정보를 담을 budget 필드
    private Integer budget;

    // ✅ [추가] 파일 정보를 담기 위한 필드
    private String profileFileName;
    private String certificationFileName;
}