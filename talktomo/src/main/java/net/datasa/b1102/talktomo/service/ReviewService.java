package net.datasa.b1102.talktomo.service;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.MailDTO;
import net.datasa.b1102.talktomo.domain.dto.ReviewDTO;
import net.datasa.b1102.talktomo.domain.entity.ReviewEntity;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.repository.ReviewRepository;
import net.datasa.b1102.talktomo.repository.ScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ScheduleRepository scheduleRepository;
    private final MailService mailService;

    // (기존 submit, delete 등 메소드는 수정 없이 그대로 유지됩니다.)
    public void submitStudentRatingOnly(ReviewDTO reviewDTO, String currentUserId) {
        findAndValidateSchedule(reviewDTO.getSlotId(), currentUserId, true);
        ReviewEntity review = reviewRepository.findById(reviewDTO.getSlotId())
                .orElseGet(() -> createNewReview(scheduleRepository.findById(reviewDTO.getSlotId())
                        .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 수업 ID입니다: " + reviewDTO.getSlotId()))));

        review.setTutorRating(reviewDTO.getTutorRating());
        reviewRepository.save(review);
    }

    public void submitStudentReview(ReviewDTO reviewDTO, String currentUserId) {
        findAndValidateSchedule(reviewDTO.getSlotId(), currentUserId, true);
        ReviewEntity review = reviewRepository.findById(reviewDTO.getSlotId())
                .orElseGet(() -> createNewReview(scheduleRepository.findById(reviewDTO.getSlotId())
                        .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 수업 ID입니다: " + reviewDTO.getSlotId()))));

        // ▼▼▼▼▼ [이 부분을 수정합니다] ▼▼▼▼▼
        // DTO로 전달받은 평점 값이 null이 아닐 경우에만, Entity의 값을 업데이트합니다.
        if (reviewDTO.getTutorRating() != null) {
            review.setTutorRating(reviewDTO.getTutorRating());
        }
        // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲
        review.setComment(reviewDTO.getComment());
        reviewRepository.save(review);
    }

    public void deleteStudentReview(Integer slotId, String currentUserId) {
        ReviewEntity review = reviewRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 리뷰입니다. ID: " + slotId));
        if (!review.getStudent().getUserId().equals(currentUserId)) {
            throw new SecurityException("리뷰를 삭제할 권한이 없습니다.");
        }
        reviewRepository.deleteById(slotId);
    }

    public void submitTutorFeedback(ReviewDTO reviewDTO, String currentUserId) {
        ScheduleEntity schedule = findAndValidateSchedule(reviewDTO.getSlotId(), currentUserId, false);
        ReviewEntity review = reviewRepository.findById(reviewDTO.getSlotId())
                .orElseGet(() -> createNewReview(schedule));
        if (reviewDTO.getStudentRating() != null) {
            review.setStudentRating(reviewDTO.getStudentRating());
        }
        if (reviewDTO.getFeedback() != null && !reviewDTO.getFeedback().isEmpty()) {
            review.setFeedback(reviewDTO.getFeedback());
            MailDTO feedbackMail = MailDTO.builder()
                    .receiver(schedule.getStudent().getUserId())
                    .title("[수업 피드백] " + schedule.getScheduleSlot().getTutor().getName() + " 튜터님의 피드백이 도착했습니다.")
                    .content(reviewDTO.getFeedback())
                    .build();
            mailService.sendMail(feedbackMail, currentUserId);
        }
        reviewRepository.save(review);
    }

    private ReviewEntity createNewReview(ScheduleEntity schedule) {
        return ReviewEntity.builder()
                .scheduleEntity(schedule)
                .student(schedule.getStudent())
                .tutor(schedule.getScheduleSlot().getTutor())
                .tutorRating((byte)3)
                .studentRating((byte)3)
                .build();
    }

    private ScheduleEntity findAndValidateSchedule(Integer slotId, String currentUserId, boolean isStudent) {
        ScheduleEntity schedule = scheduleRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 수업입니다. ID: " + slotId));
        String expectedUserId = isStudent ? schedule.getStudent().getUserId() : schedule.getScheduleSlot().getTutor().getUserId();

        if (!expectedUserId.equals(currentUserId)) {
            throw new SecurityException("이 수업을 평가할 권한이 없습니다.");
        }
        return schedule;
    }

    // ▼▼▼▼▼ [수정된 메소드] 튜터 프로필 리뷰 정보 제공 로직 ▼▼▼▼▼

    @Transactional(readOnly = true)
    public List<ReviewDTO> getReviewsForTutor(String tutorId) {
        // ✅ [수정] 현재 Repository의 'findStudentReviewsForTutor' 메소드를 사용하도록 변경
        List<ReviewEntity> reviews = reviewRepository.findStudentReviewsForTutor(tutorId);
        return reviews.stream()
                .map(this::entityToDto)
                .collect(Collectors.toList());
    }

    // ✅ [수정] 리뷰 개수를 세는 메소드는 컨트롤러에서 처리하도록 최적화되므로 이 서비스에서는 삭제하거나 주석 처리해도 됩니다.
    // @Transactional(readOnly = true)
    // public long getReviewCountForTutor(String tutorId) {
    //     return reviewRepository.countByTutor_UserIdAndCommentIsNotNull(tutorId);
    // }

    @Transactional(readOnly = true)
    public double getAverageRatingForTutor(String tutorId) {
        // ✅ [수정] 현재 Repository의 'findAverageRatingByTutorId' 메소드를 사용하고, null일 경우 0.0을 반환하도록 처리
        Double averageRating = reviewRepository.findAverageRatingByTutorId(tutorId);
        return averageRating == null ? 0.0 : averageRating;
    }

    private ReviewDTO entityToDto(ReviewEntity entity) {
        return ReviewDTO.builder()
                .slotId(entity.getSlotId())
                .studentId(entity.getStudent().getUserId())
                .studentName(entity.getStudent().getName())
                .tutorRating(entity.getTutorRating())
                .comment(entity.getComment())
                .lessonTime(entity.getScheduleEntity().getScheduleSlot().getLessonTime())
                .build();
    }
    // ▲▲▲▲▲ [수정된 메소드 끝] ▲▲▲▲▲

    // ReviewService 클래스 안에 아래 메소드를 추가하세요.

    @Transactional(readOnly = true)
    public long getRatingCountForTutor(String tutorId) {
        return reviewRepository.countByTutorWithRating(tutorId);
    }
}