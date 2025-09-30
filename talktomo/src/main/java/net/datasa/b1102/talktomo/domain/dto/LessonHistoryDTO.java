package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;

/**
 * 학생 대시보드의 '수업 이력' 목록에 필요한 데이터를 담는 DTO(Data Transfer Object)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LessonHistoryDTO {

    // 기존 수업 정보를 그대로 담을 필드 (ScheduleEntity)
    private ScheduleEntity schedule;

    // 리뷰 작성 여부를 담을 추가 필드 (boolean)
    private boolean alreadyReviewed;

    private boolean ratingSubmitted; // 평점 제출 여부
    private boolean commentSubmitted; // 코멘트(리뷰) 제출 여부
    private long daysLeft; // 리뷰 작성 남은 기간 (일)

    // ▼▼▼▼▼ [이 부분을 추가하세요] ▼▼▼▼▼
    // 튜터용 필드 (튜터가 학생에게 피드백을 줬는지)
    private boolean feedbackRatingSubmitted;
    private boolean feedbackTextSubmitted;
    // ▲▲▲▲▲ [추가 완료] ▲▲▲▲▲

}