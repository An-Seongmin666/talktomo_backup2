package net.datasa.b1102.talktomo.service;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.LessonHistoryDTO;
import net.datasa.b1102.talktomo.domain.entity.ReviewEntity;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.repository.ReviewRepository;
import net.datasa.b1102.talktomo.repository.ScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Optional;

/**
 * 학생, 튜터 등의 대시보드에 필요한 데이터를 조회하고 가공하는 서비스 클래스.
 * 복잡한 데이터 조회 및 비즈니스 로직을 담당합니다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final ScheduleRepository scheduleRepository;
    private final ReviewRepository reviewRepository;

    /**
     * 학생의 수업 이력을 조회하고, 각 수업마다 리뷰 작성 여부를 확인합니다.
     * @param studentId 현재 로그인한 학생의 ID
     * @return 리뷰 작성 가능 여부가 포함된 수업 이력 DTO 목록
     */
    public List<LessonHistoryDTO> getStudentLessonHistory(String studentId) {
        // 1. Repository를 통해 학생 ID로 모든 수업 이력을 최신순으로 조회합니다.
        List<ScheduleEntity> history = scheduleRepository.findByStudentUserIdOrderBySlotIdDesc(studentId);

        // 2. 조회된 Entity 리스트를 화면에 전달하기 위한 DTO 리스트로 변환합니다.
        return history.stream()
                .map(this::toLessonHistoryDTO)
                .collect(Collectors.toList());
    }

    // ▼▼▼▼▼ [여기에 새로운 기능 추가] ▼▼▼▼▼
    /**
     * [신규 메소드]
     * 학생의 '완료된' 수업 목록과 함께 각 수업의 상세 리뷰 상태(평점, 코멘트, 남은 기간)를 조회합니다.
     * 학생 대시보드에 표시될 데이터를 생성하는 데 사용됩니다.
     * @param studentId 조회할 학생의 ID
     * @return 상세 리뷰 상태가 포함된 LessonHistoryDTO 목록
     */
    public List<LessonHistoryDTO> getStudentLessonHistoryWithReviewStatus(String studentId) {
        // 1. 학생의 'completed' 상태인 수업만 최신순으로 조회합니다.
        // ▼▼▼▼▼ [호출하는 메소드 이름만 변경합니다] ▼▼▼▼▼
        // 1. 학생의 'completed' 상태인 수업만 최신순으로 조회합니다.
        List<ScheduleEntity> completedSchedules = scheduleRepository.findCompletedSchedulesByStudentIdAndState(studentId, "completed");
        // ▲▲▲▲▲ [변경 완료] ▲▲▲▲▲

        // 2. 각 수업을 순회하며 상세 리뷰 상태를 계산합니다.
        return completedSchedules.stream().map(schedule -> {
            Optional<ReviewEntity> reviewOpt = reviewRepository.findById(schedule.getSlotId());

            // 평점 제출 여부: 리뷰가 존재하고, 평점(tutorRating)이 null이 아니면 true
            boolean ratingSubmitted = reviewOpt.isPresent() && reviewOpt.get().getTutorRating() != null;
            // 코멘트 제출 여부: 리뷰가 존재하고, 코멘트가 null이 아니면서 비어있지 않으면 true
            boolean commentSubmitted = reviewOpt.isPresent() && reviewOpt.get().getComment() != null && !reviewOpt.get().getComment().isBlank();

            // ▼▼▼▼▼ [이 부분을 수정했습니다] ▼▼▼▼▼
            // 리뷰 작성까지 남은 기간을 '날짜' 기준으로 계산합니다.
            LocalDate lessonDate = schedule.getScheduleSlot().getLessonTime().toLocalDate();
            LocalDate today = LocalDate.now();

            // 수업일로부터 오늘까지 며칠이 지났는지 계산
            long daysPassed = ChronoUnit.DAYS.between(lessonDate, today);

            // 남은 일수 계산 (7일 이내인 경우에만)
            long daysLeft = (daysPassed >= 0 && daysPassed <= 7) ? 7 - daysPassed : 0;
            // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲

            // 계산된 모든 정보를 LessonHistoryDTO에 담아 반환합니다.
            return LessonHistoryDTO.builder()
                    .schedule(schedule)
                    .ratingSubmitted(ratingSubmitted)
                    .commentSubmitted(commentSubmitted)
                    .daysLeft(daysLeft)
                    .build();
        }).collect(Collectors.toList());
    }
    // ▲▲▲▲▲ [새로운 기능 추가 완료] ▲▲▲▲▲

    // [수정] 학생의 '오늘' 승인된 수업 목록을 조회하도록 변경
    public List<ScheduleEntity> getApprovedSchedulesForStudent(String studentId) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
        return scheduleRepository.findByStudentIdAndStateAndLessonTimeBetween(studentId, startOfDay, endOfDay);
    }

    // [수정] 튜터의 '오늘' 승인된 수업 목록을 조회하도록 변경
    public List<ScheduleEntity> getApprovedSchedulesForTutor(String tutorId) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
        return scheduleRepository.findByTutorIdAndStateAndLessonTimeBetween(tutorId, startOfDay, endOfDay);
    }

    /**
     * ScheduleEntity를 LessonHistoryDTO로 변환하는 헬퍼(helper) 메소드.
     * 이 과정에서 리뷰 작성 여부를 확인하여 DTO에 함께 담습니다.
     */
    private LessonHistoryDTO toLessonHistoryDTO(ScheduleEntity schedule) {
        // review 테이블에 해당 수업(slot_id)에 대한 리뷰가 이미 존재하는지 확인합니다.
        boolean alreadyReviewed = reviewRepository.existsById(schedule.getSlotId());

        // 최종적으로 화면(HTML)에 전달될 DTO 객체를 생성하여 반환합니다.
        return LessonHistoryDTO.builder()
                .schedule(schedule)
                .alreadyReviewed(alreadyReviewed)
                .build();
    }

    /**
     * ▼▼▼▼▼ [이 메소드를 새로 추가하세요] ▼▼▼▼▼
     * 튜터의 완료된 수업 목록과 각 수업의 피드백 작성 상태를 함께 조회합니다.
     * @param tutorId 튜터의 ID
     * @return LessonHistoryDTO 리스트
     */
    public List<LessonHistoryDTO> getTutorLessonHistoryWithFeedbackStatus(String tutorId) {
        // ▼▼▼▼▼ [이 부분을 수정합니다] ▼▼▼▼▼
        // 1. 시간 조건 없이 'completed' 상태인 수업 목록을 가져오도록 메소드 호출을 변경합니다.
        List<ScheduleEntity> completedSchedules = scheduleRepository.findCompletedSchedulesByTutorIdAndState(tutorId, "completed");
        // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲

        // 2. 각 수업(Schedule)을 순회하며 DTO로 변환합니다.
        return completedSchedules.stream().map(schedule -> {
            // 3. 각 수업에 해당하는 리뷰(피드백) 정보를 조회합니다.
            Optional<ReviewEntity> reviewOpt = reviewRepository.findById(schedule.getSlotId());
            boolean feedbackRatingSubmitted = false;
            boolean feedbackTextSubmitted = false;

            if (reviewOpt.isPresent()) {
                ReviewEntity review = reviewOpt.get();
                // 학생 평점(studentRating)이 있으면 true
                feedbackRatingSubmitted = review.getStudentRating() != null;
                // 튜터 피드백(feedback)이 있으면 true
                feedbackTextSubmitted = review.getFeedback() != null && !review.getFeedback().isBlank();
            }

            // 4. 피드백 작성까지 남은 기간을 계산합니다. (수업 시작 시간 기준 7일)
            // ▼▼▼▼▼ [이 부분을 수정합니다] ▼▼▼▼▼
            LocalDate lessonDate = schedule.getScheduleSlot().getLessonTime().toLocalDate(); // 시간 정보를 제외한 날짜만 추출
            long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), lessonDate.plusDays(7)); // 날짜 기준으로 계산
            if (daysLeft < 0) daysLeft = 0; // 음수일 경우 0으로 처리
            // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲

            // 5. 최종적으로 DTO 객체를 만들어 반환합니다.
            return LessonHistoryDTO.builder()
                    .schedule(schedule)
                    .daysLeft(daysLeft)
                    .feedbackRatingSubmitted(feedbackRatingSubmitted)
                    .feedbackTextSubmitted(feedbackTextSubmitted)
                    .build();

        }).collect(Collectors.toList());
    }

    // ▲▲▲▲▲ [여기까지 추가] ▲▲▲▲▲
}