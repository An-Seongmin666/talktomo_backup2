package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 리뷰 정보를 데이터베이스에 저장하기 위한 Entity 클래스입니다.
 * review 테이블과 매핑됩니다.
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "review")
public class ReviewEntity {

    /**
     * 리뷰의 고유 식별자. 스케줄 ID를 기본 키로 사용합니다.
     */
    @Id
    @Column(name = "slot_id")
    private Integer slotId;

    /**
     * 이 리뷰가 속한 스케줄 정보.
     * ScheduleEntity와의 일대일 관계를 나타내며, schedule_id를 외래 키로 사용합니다.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @MapsId // scheduleId 필드를 ScheduleEntity의 기본 키와 매핑합니다.
    @JoinColumn(name = "slot_id")
    private ScheduleEntity scheduleEntity;

    /**
     * 리뷰를 작성한 학생 정보.
     * UserEntity와의 다대일 관계를 나타냅니다.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", referencedColumnName = "user_id", nullable = false)
    private UserEntity student;

    /**
     * 리뷰의 대상이 된 튜터 정보.
     * UserEntity와의 다대일 관계를 나타냅니다.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tutor_id", referencedColumnName = "user_id", nullable = false)
    private UserEntity tutor;

    // db에 저장이 안되는 오류 수정 (2025.09.25 정진영)
    // db 변화 없음
    /**
     * 튜터에 대한 평점 (1~5점).
     */
    @Column(name = "tutor_rating", columnDefinition = "tinyint check (tutor_rating in (1,2,3,4,5))")
    private Byte tutorRating;

    /**
     * 학생에 대한 평점 (1~5점).
     */
    @Column(name = "student_rating", columnDefinition = "tinyint check (student_rating in (1,2,3,4,5))")
    private Byte studentRating;

    /**
     * 학생이 작성한 리뷰 내용.
     */
    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    /**
     * 튜터가 남긴 피드백.
     */
    @Column(name = "feedback", columnDefinition = "TEXT")
    private String feedback;
}
