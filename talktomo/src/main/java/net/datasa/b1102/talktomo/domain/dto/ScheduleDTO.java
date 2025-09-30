package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 스케줄관리 DTO
 */

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor

public class ScheduleDTO {
    private Integer slotId;             //슬롯아이디
    private String studentId;           //학생아이디
    private String fromStudentMessage;  //학생으로부터의메시지
    private String fromTutorMessage;    //튜터로부터의메시지
    //private String lessonUrl;           //수업url
    private String state;               //승인상태

}
