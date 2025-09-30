package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회원 정보(공통) DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    String userId;      //회원 ID
    String password;    //회원 PW
    String userRole;    //회원 구분 (학생, 튜터, 관리자)
    String state;       //회원 상태 (활성, 차단, 휴면, 탈퇴)
    String email;       //회원 이메일
    String name;        //회원 이름
    String gender;      //회원 성별
}
