package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.datasa.b1102.talktomo.domain.entity.ScheduleSlotEntity;

import java.time.LocalDateTime;

/**
 * 가능한 시간 설정을 위한 스케줄 관리 DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleSlotDTO {
    private Integer slotId;
    private String tutorId;
    private LocalDateTime lessonTime;
    private Byte isAvailable;

    // Entity를 DTO로 변환하는 정적 메소드 추가
    public static ScheduleSlotDTO toDTO(ScheduleSlotEntity entity) {
        return new ScheduleSlotDTO(
                entity.getSlotId(),
                entity.getTutor().getUserId(),
                entity.getLessonTime(),
                entity.getIsAvailable()
        );
    }
}