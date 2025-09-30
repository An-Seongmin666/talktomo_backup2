package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;

/**
 * 가능한 시간 설정을 위한 스케줄 관리 Entity
 */


@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "scheduleslot")

public class
ScheduleSlotEntity {
    // pk이자 fk
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "slot_id", nullable = false)
    private Integer slotId;     //slot_id 컬럼을 필드로 매핑,값 자체를 저장

    // fk -> 튜터 (UserEntity 참조)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tutor_id", referencedColumnName = "user_id", nullable = false)
    private UserEntity tutor;

    @Column(name = "lesson_time", nullable = false)
    private LocalDateTime lessonTime;

    @Column(name= "is_available", columnDefinition = "tinyint default 0 check (state_receiver in (0, 1))", nullable = false )
    private Byte isAvailable = 1; // DEFAULT 1

}