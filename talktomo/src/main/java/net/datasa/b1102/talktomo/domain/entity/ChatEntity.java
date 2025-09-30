//package net.datasa.b1102.talktomo.domain.entity;
//
//import jakarta.persistence.*;
//import lombok.AllArgsConstructor;
//import lombok.Builder;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//import org.springframework.data.annotation.CreatedDate;
//import org.springframework.data.jpa.domain.support.AuditingEntityListener;
//
//import java.time.LocalDateTime;
//
//@Builder
//@Data
//@NoArgsConstructor
//@AllArgsConstructor
//@EntityListeners(AuditingEntityListener.class) // 저장, 수정 시간 처리 Annotation
//@Entity
//@Table(name = "chat")
//public class ChatEntity {
//    @Id
//    @Column(name = "slot_id", nullable = false)
//    private Integer slotId;          // 슬롯 ID
//
//    @OneToOne //(mappedBy = "schedule", cascade = CascadeType.ALL, orphanRemoval = true)
//    @JoinColumn(name = "slot_id", referencedColumnName = "slot_id", insertable = false, updatable = false)
//    private ScheduleEntity scheduleEntity;  //ScheduleEntity 라는 엔티티와 1:1매핑
//
//    @ManyToOne
//    @JoinColumn(name= "sender_user_id", nullable = false)
//    private UserEntity senderUser;      // 작성자 ID
//
//    @Column(name="content", nullable = false, columnDefinition = "TEXT")
//    private String content;    // 메시지 내용
//
//    @Column(name="send_at", nullable = false, columnDefinition = "timestamp default current_timestamp")
//    @CreatedDate // 저장 시간 처리 Annotation
//    private LocalDateTime sendAt;    // 메시지 전송 시간
//}
