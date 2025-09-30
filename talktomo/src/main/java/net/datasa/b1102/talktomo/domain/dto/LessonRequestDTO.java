
package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**수업신청,승인 상태.
 * 승인 신청 중인지, 승인 완료되어서 수업이 확정된 상태인지 기록. 재로그인시에도 유지
 **/

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LessonRequestDTO {
    private String tutorId;         // 신청할 튜터의 ID
    private List<Integer> slotIds;  // 신청할 스케줄 슬롯의 ID 목록
    private String fromStudentMessage;  //학생으로부터의메시지
}