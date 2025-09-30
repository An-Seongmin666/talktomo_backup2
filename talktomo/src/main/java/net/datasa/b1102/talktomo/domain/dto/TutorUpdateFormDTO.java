package net.datasa.b1102.talktomo.domain.dto;

import lombok.Data;

/**
 * 마이페이지에서 튜터 정보 수정을 요청할 때 사용하는 전용 DTO
 * HTML form의 input name과 필드명이 일치해야 합니다.
 */
@Data
public class TutorUpdateFormDTO {

    // UserEntity 관련 필드
    private String password;
    private String email;
    private String name;
    private String gender;

    // TutorEntity 관련 필드
    private String tutorId; // form의 hidden input name과 일치
    private String language;
    private boolean languageAvailable;
    private String introduction;
    private Integer budget;

}
