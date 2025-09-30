package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MailDTO {
    private Integer mail_id;                // 메일 ID
    private String sender;          // 발신자
    private String receiver;       // 수신자
    private String type;         // 메시지 유형(일반,관리자,피드백)
    private String title;            // 제목
    private String content;          // 내용
    private LocalDateTime time_send;    // 전송 시간
    private LocalDateTime time_read;    // 읽은 시간
    private Byte state_sender;        // 발신자 상태(보관,삭제)
    private Byte state_receiver;      // 수신자 상태(보관,삭제)
    // ✅ [추가] 발신자와 수신자의 실제 이름을 담을 필드
    private String senderName;
    private String receiverName;
}
