package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor; // 이 import문 추가
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.datasa.b1102.talktomo.domain.entity.StudentEntity;
import net.datasa.b1102.talktomo.domain.entity.TutorEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;

@Data
@Builder
@NoArgsConstructor      // 이 어노테이션 추가
@AllArgsConstructor
public class UserProfileDTO {
    // 공통 정보
    private String userId;
    private String userRole;
    private String email;
    private String name;
    private String gender;

    // 학생 정보 (학생일 경우에만 값이 채워짐)
    private String studentLanguage;
    private boolean languageOther;
    private Integer budgetTop;
    private Integer budgetBottom;

    // 튜터 정보 (튜터일 경우에만 값이 채워짐)
    private String tutorLanguage;
    private boolean languageAvailable;
    private String introduction;
    private Integer budget;
    private String profileThumbFileName; // 썸네일 이미지

    // Entity -> DTO 변환 메소드
    public static UserProfileDTO toDTO(UserEntity user, StudentEntity student, TutorEntity tutor) {
        UserProfileDTOBuilder builder = UserProfileDTO.builder()
                .userId(user.getUserId())
                .userRole(user.getUserRole())
                .email(user.getEmail())
                .name(user.getName())
                .gender(user.getGender());

        if ("student".equals(user.getUserRole()) && student != null) {
            builder.studentLanguage(student.getLanguage())
                    .languageOther(student.isLanguageOther())
                    .budgetTop(student.getBudgetTop())
                    .budgetBottom(student.getBudgetBottom());
        }

        if ("tutor".equals(user.getUserRole()) && tutor != null) {
            builder.tutorLanguage(tutor.getLanguage())
                    .languageAvailable(tutor.isLanguageAvailable())
                    .introduction(tutor.getIntroduction())
                    .budget(tutor.getBudget())
                    .profileThumbFileName(tutor.getProfileThumbFileName());
        }

        return builder.build();
    }
}