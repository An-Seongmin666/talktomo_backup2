package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 리뷰 정보 DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewDTO {
   private Integer slotId;     // 스케줄 ID
   private String studentId;       // 학생 ID
   private String tutorId;         // 튜터 ID
   private Byte tutorRating;    // 튜터 평점 (1~5)
   private Byte studentRating;  // 학생 평점 (1~5)
   private String comment;         // 학생 -> 튜터 리뷰 내용
   private String feedback;        // 튜터 -> 학생 피드백
   // ✅ [추가] 리뷰를 작성한 학생의 실제 이름을 담을 필드
   private String studentName;
   private LocalDateTime lessonTime; // [추가] 수업 시간을 담을 필드
}