package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회원 정보(학생) DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentDTO {
    private String studentId;           //회원 ID
    private String language;            //학습 언어
    private boolean languageOther;      //타 언어 가능 선호
    private Integer budgetTop;          //수업료 필터링(최대)
    private Integer budgetBottom;       //수업료 필터링(최저)
}
