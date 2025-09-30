package net.datasa.b1102.talktomo.domain.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

/**
 * 관리자 대시보드 및 통계 페이지에 사용될 데이터를 담는 DTO (수정)
 */
@Data
@Builder
public class StatisticsDTO {
    // 대시보드 상단 카드용 기본 통계 (어제 마감 기준)
    private long totalUserCount;
    private long totalTutorCount;
    private long lessonsYesterdayCount; // 이름 변경: lessonsTodayCount -> lessonsYesterdayCount
    private long newUsersYesterdayCount;  // 이름 및 기능 변경: newApplicationsCount -> newUsersYesterdayCount

    // 전일 대비 증감률 필드
    private Double userTrend;
    private Double tutorTrend;
    private Double lessonTrend;
    private Double newUserTrend; // 신규 가입자 증감률 필드 추가

    // 통계 페이지 차트용 데이터
    private ChartData userJoinTrend;
    private ChartData lessonCountTrend;
    private ChartData lessonCategoryRatio;

    /**
     * Chart.js 라이브러리에 사용될 데이터 구조
     */
    @Data
    @Builder
    public static class ChartData {
        private List<String> labels;
        private List<Long> data;
        private String periodDescription;
    }
}