package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;

/**
 * 스케줄 관리 Entity
 */

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "schedule")
@Check(constraints = "state IN ('approved','pending','rejected','completed')")


public class ScheduleEntity {
    // pk이자 fk
    @Id
    @Column(name = "slot_id", nullable = false)
    private Integer slotId;     //slot_id 컬럼을 필드로 매핑,값 자체를 저장

    @OneToOne //slot_id를 기준으로 schedule_slot 테이블과 조인. 객체 전체 바로 접근해서 가져올 수 있음.
    @MapsId // [추가] 이 관계를 통해 ID를 매핑하도록 설정합니다.
    @JoinColumn(name = "slot_id")  // [수정] ID를 @MapsId로 관리하므로 insertable/updatable 속성을 제거합니다.
    private ScheduleSlotEntity scheduleSlot;    //ScheduleSlotEntity라는 엔티티와 1:1매핑


    // fk -> 학생 (UserEntity 참조)
    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private UserEntity student;

    @Column(name = "from_student_message")
    private String fromStudentMessage;

    @Column(name = "from_tutor_message")
    private String fromTutorMessage;

    @Column(name = "memo_student", columnDefinition = "TEXT")
    private String memoStudent;

    @Column(name = "memo_tutor", columnDefinition = "TEXT")
    private String memoTutor;

//    @Column(name= "lesson_url", length = 255)
//    private String lessonUrl;

    @Column(name = "state", nullable = false, length = 30)
    private String state;

    @Column(name = "payment_intent_id")
    private String paymentIntentId;

}
