package net.datasa.b1102.talktomo.domain.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 튜터의 스케줄 승인/거절 요청을 처리하기 위한 DTO
 */
@Data
@NoArgsConstructor
public class ScheduleUpdateDTO {
    private String state; // "approved" 또는 "rejected"
    private String fromTutorMessage; // 튜터가 학생에게 보내는 메시지
}
