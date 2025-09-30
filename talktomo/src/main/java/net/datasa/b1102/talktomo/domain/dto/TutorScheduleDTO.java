package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 가능한 시간 설정을 위한 스케줄 관리 DTO
 * ScheduleSlotDTO는 튜터가 자신의 스케줄을 만들고 수정하는(관리하는) 기능
 * TutorScheduleDTO는 그렇게 만들어진 스케줄 정보와 학생의 정보를 조합하여, 보여주는(조회하는) 기능
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TutorScheduleDTO {
    private List<LocalDateTime> bookedSlots;          // 튜터의 모든 '예약/대기' 시간
    private List<LocalDateTime> myConfirmedLessons;   // '나의 확정된' 수업 시간
    private List<LocalDateTime> myPendingLessons;     // '나의 대기중인' 수업 시간
    private List<LocalDateTime> myConflictedLessons;  // '내가 다른 튜터와' 수업하는 시간 (시간 겹침 확인용)
    // ★★★ 바로 이 부분입니다! ★★★
    // @Builder.Default 어노테이션을 사용하여
    // 이 필드가 null이 아닌 빈 HashMap으로 초기화되도록 보장합니다.
    @Builder.Default
    private Map<String, Integer> availableSlotIds = new HashMap<>();        // key: 시간 문자열, value: 숫자 slotId 형태의 Map
}