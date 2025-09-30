package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentProfileModalDTO {
    private String studentId;
    private String studentName;
    private Double averageRating; // 튜터들이 평가한 평균 평점
    private boolean isBlacklisted; // 현재 튜터가 블랙리스트에 추가했는지 여부
    private long totalCompletedLessons; // [추가] 총 완료 수업 횟수
    private List<CompletedLesson> recentLessons; // 최근 완료 수업 목록

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CompletedLesson {
        private LocalDateTime lessonTime;
    }
}