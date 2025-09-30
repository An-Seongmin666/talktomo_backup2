package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class) // 저장, 수정 시간 처리 Annotation
@Entity
@Table(name = "mail")
public class MailEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mail_id", nullable = false)
    private Integer mailId;                // 메일 ID

    // user에서 제거시 같이 삭제
    @ManyToOne
    @JoinColumn(name= "sender", nullable = false)
    private UserEntity senderUser;          // 발신자

    @ManyToOne
    @JoinColumn(name= "receiver", nullable = false)
    private UserEntity receiverUser;       // 수신자

    @Column(name="type", nullable = false, columnDefinition = "varchar(30) check (type in ('normal', 'admin', 'feedback'))")
    private String type;         // 메시지 유형(일반,관리자,피드백)

    @Column(name="title", nullable = false, length = 100)
    private String title;            // 제목

    @Column(name="content", nullable = false, columnDefinition = "TEXT")
    private String content;          // 내용

    @Column(name="time_send", nullable = false, columnDefinition = "timestamp default current_timestamp")
    @CreatedDate // 저장 시간 처리 Annotation
    private LocalDateTime timeSend;    // 전송 시간

    @Column(name="time_read", columnDefinition = "timestamp")
    private LocalDateTime timeRead;    // 읽은 시간

    /*
    ================================================================================
    ✅ [버그 수정] 쪽지 발송 시 NullPointerException 방지를 위한 기본값 설정(2025.09.25 정진영)
    --------------------------------------------------------------------------------
    - [문제 원인]
      MailService의 sendMail() 메소드에서 Lombok의 @Builder를 사용하여 MailEntity 객체를 생성할 때,
      stateSender와 stateReceiver 필드에 값을 명시적으로 설정하지 않았습니다.
      이 필드들의 타입은 primitive type인 'byte'가 아닌 Wrapper class인 'Byte'이므로,
      초기값이 자동으로 0이 아닌 'null'이 됩니다.

    - [에러 발생]
      'null' 상태인 필드를 데이터베이스에 저장하려고 시도하자, DB 테이블에 정의된 NOT NULL 제약조건에 위배되어
      'org.hibernate.PropertyValueException' (not-null property references a null or transient value) 에러가 발생했습니다.

    - [해결 방법]
      Lombok의 @Builder.Default 어노테이션을 사용하여, 빌더 패턴으로 객체를 생성할 때
      이 필드들이 명시적으로 설정되지 않으면 자동으로 지정된 기본값(0, '보관' 상태)을 갖도록 수정했습니다.
      이를 통해 객체가 생성될 때 항상 유효한 초기 상태를 보장하여 에러를 해결합니다.
    ================================================================================
    */
    @Builder.Default // ✅ 빌더 사용 시 이 필드의 기본값을 0으로 설정
    @Column(name="state_sender", nullable = false, columnDefinition = "tinyint default 0 check (state_sender in (0, 1))")
    private Byte stateSender = 0; // 발신자 상태(0: 보관, 1: 삭제)

    @Builder.Default // ✅ 빌더 사용 시 이 필드의 기본값을 0으로 설정
    @Column(name="state_receiver", nullable = false, columnDefinition = "tinyint default 0 check (state_receiver in (0, 1))")
    private Byte stateReceiver = 0; // 수신자 상태(0: 보관, 1: 삭제)
}
