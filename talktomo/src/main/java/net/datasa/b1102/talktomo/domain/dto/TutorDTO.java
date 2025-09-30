package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회원 정보(튜터) DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TutorDTO {
    private String tutorId;                     //회원 ID
    private String language;                    //가르치는 언어
    private boolean languageAvailable;          //타 언어 가능 여뷰
    private String introduction;                //튜터 소개글
    private Integer budget;                     //시간당 수업료
    private String profileThumbFileName;
}
