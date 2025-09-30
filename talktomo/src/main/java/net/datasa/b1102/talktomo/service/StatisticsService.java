package net.datasa.b1102.talktomo.service;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.StatisticsDTO;
import net.datasa.b1102.talktomo.repository.ScheduleRepository;
import net.datasa.b1102.talktomo.repository.TutorRepository;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticsService {

    private final UserRepository userRepository;
    private final TutorRepository tutorRepository;
    private final ScheduleRepository scheduleRepository;

    public StatisticsDTO getDashboardStatistics(String period) {
        // --- 1. 날짜 기준 설정 ---
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDate dayBefore = yesterday.minusDays(1);

        // 어제 날짜 범위
        LocalDateTime startOfYesterday = yesterday.atStartOfDay();
        LocalDateTime endOfYesterday = yesterday.atTime(LocalTime.MAX);

        // 그저께 날짜 범위
        LocalDateTime startOfDayBefore = dayBefore.atStartOfDay();
        LocalDateTime endOfDayBefore = dayBefore.atTime(LocalTime.MAX);

        // --- 2. 어제자 현황 수치 계산 ---
        long totalUserCount = userRepository.countByJoinTimeBefore(endOfYesterday);
        long totalTutorCount = userRepository.countByUserRoleAndJoinTimeBefore("tutor", endOfYesterday);
        long lessonsYesterdayCount = scheduleRepository.countCompletedLessonsBetween(startOfYesterday, endOfYesterday);
        long newUsersYesterdayCount = userRepository.countByJoinTimeBetween(startOfYesterday, endOfYesterday);
        long newApplicationsCount = tutorRepository.countByApproval("apply_request"); // 이 값은 계속 유지

        // --- 3. 그저께자 현황 수치 계산 (증감률 비교용) ---
        long totalUsersDayBefore = userRepository.countByJoinTimeBefore(endOfDayBefore);
        long totalTutorsDayBefore = userRepository.countByUserRoleAndJoinTimeBefore("tutor", endOfDayBefore);
        long lessonsDayBeforeCount = scheduleRepository.countCompletedLessonsBetween(startOfDayBefore, endOfDayBefore);
        long newUsersDayBeforeCount = userRepository.countByJoinTimeBetween(startOfDayBefore, endOfDayBefore);

        // --- 4. 증감률 계산 ---
        Double userTrend = calculateTrend(totalUserCount, totalUsersDayBefore);
        Double tutorTrend = calculateTrend(totalTutorCount, totalTutorsDayBefore);
        Double lessonTrend = calculateTrend(lessonsYesterdayCount, lessonsDayBeforeCount);
        Double newUserTrend = calculateTrend(newUsersYesterdayCount, newUsersDayBeforeCount);

        // --- 5. 차트 데이터 생성 ---
        StatisticsDTO.ChartData userJoinTrend = getUserJoinTrend(period);
        StatisticsDTO.ChartData lessonCountTrend = getLessonCountTrend(period);
        StatisticsDTO.ChartData lessonCategoryRatio = getLessonCategoryRatio();

        // --- 6. 최종 DTO 빌드 및 반환 ---
        return StatisticsDTO.builder()
                .totalUserCount(totalUserCount)
                .totalTutorCount(totalTutorCount)
                .lessonsYesterdayCount(lessonsYesterdayCount)
                .newUsersYesterdayCount(newUsersYesterdayCount)
                .userTrend(userTrend)
                .tutorTrend(tutorTrend)
                .lessonTrend(lessonTrend)
                .newUserTrend(newUserTrend)
                .userJoinTrend(userJoinTrend)
                .lessonCountTrend(lessonCountTrend)
                .lessonCategoryRatio(lessonCategoryRatio)
                .build();
    }

    private Double calculateTrend(long current, long previous) {
        if (previous == 0) {
            return (current > 0) ? 100.0 : 0.0;
        }
        return ((double) (current - previous) / previous) * 100.0;
    }

    // getUserJoinTrend, getLessonCountTrend, getLessonCategoryRatio 메소드는 기존과 동일하게 유지

    private StatisticsDTO.ChartData getUserJoinTrend(String period) {
        LocalDate today = LocalDate.now();
        LocalDateTime endDateTime = today.atTime(LocalTime.MAX);
        int days = "monthly".equals(period) ? 30 : 7;
        LocalDateTime startDateTime = today.minusDays(days - 1).atStartOfDay();

        List<String> labels = new ArrayList<>();
        List<Long> data = new ArrayList<>();
        DateTimeFormatter dayFormatter = DateTimeFormatter.ofPattern("MM.dd");
        LocalDate startOfPeriod = startDateTime.toLocalDate();
        for (int i = 0; i < days; i++) {
            labels.add(startOfPeriod.plusDays(i).format(dayFormatter));
        }

        List<Object[]> queryResult = userRepository.countUsersByJoinDateBetween(startDateTime, endDateTime);

        Map<LocalDate, Long> countsByDate = queryResult.stream()
                .collect(Collectors.toMap(
                        row -> ((java.sql.Date) row[0]).toLocalDate(),
                        row -> (Long) row[1]
                ));

        for (int i = 0; i < days; i++) {
            LocalDate currentDate = startOfPeriod.plusDays(i);
            data.add(countsByDate.getOrDefault(currentDate, 0L));
        }

        String description = startDateTime.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy.MM.dd")) + " ~ " +
                endDateTime.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy.MM.dd"));

        return StatisticsDTO.ChartData.builder()
                .labels(labels)
                .data(data)
                .periodDescription(description)
                .build();
    }

    private StatisticsDTO.ChartData getLessonCountTrend(String period) {
        LocalDate today = LocalDate.now();
        LocalDateTime endDateTime = today.atTime(LocalTime.MAX);
        int days = "monthly".equals(period) ? 30 : 7;
        LocalDateTime startDateTime = today.minusDays(days - 1).atStartOfDay();

        List<String> labels = new ArrayList<>();
        List<Long> data = new ArrayList<>();
        DateTimeFormatter dayFormatter = DateTimeFormatter.ofPattern("MM.dd");
        LocalDate startOfPeriod = startDateTime.toLocalDate();
        for (int i = 0; i < days; i++) {
            labels.add(startOfPeriod.plusDays(i).format(dayFormatter));
        }

        List<Object[]> queryResult = scheduleRepository.countCompletedLessonsByDateBetween(startDateTime, endDateTime);

        Map<LocalDate, Long> countsByDate = queryResult.stream()
                .collect(Collectors.toMap(
                        row -> ((java.sql.Date) row[0]).toLocalDate(),
                        row -> (Long) row[1]
                ));

        for (int i = 0; i < days; i++) {
            LocalDate currentDate = startOfPeriod.plusDays(i);
            data.add(countsByDate.getOrDefault(currentDate, 0L));
        }

        String description = startDateTime.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy.MM.dd")) + " ~ " +
                endDateTime.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy.MM.dd"));

        return StatisticsDTO.ChartData.builder()
                .labels(labels)
                .data(data)
                .periodDescription(description)
                .build();
    }

    private StatisticsDTO.ChartData getLessonCategoryRatio() {
        // TODO: 실제 데이터 기반으로 변경 필요
        return StatisticsDTO.ChartData.builder()
                .labels(List.of("비즈니스", "일상회화", "JLPT", "문화", "시험 대비"))
                .data(List.of(320L, 180L, 95L, 110L, 75L))
                .build();
    }
}