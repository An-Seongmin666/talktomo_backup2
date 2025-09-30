package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 모든 회원가입 필드를 담을 수 있는 통합 DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class JoinDTO {
    // User 공통 정보
    private String userId;
    private String password;
    private String email;
    private String name;
    private String gender;
    private String userRole; // "student" 또는 "tutor"

    // Student 추가 정보
    private String studentLanguage;
    private boolean languageOther;
    private Integer budgetTop;
    private Integer budgetBottom;

    // Tutor 추가 정보
    private String tutorLanguage;
    private boolean languageAvailable;
    private String introduction;
    private Integer budget;
}