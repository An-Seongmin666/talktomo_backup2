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
public class ChatDTO {
    private Integer slot_id;          // 슬롯 ID
    private String sender_user_id;      // 작성자 ID
    private String content;    // 메시지 내용
    private LocalDateTime send_at;    // 메시지 전송 시간

    private String type;    // 전송 타입, 실제 사용 x
}
