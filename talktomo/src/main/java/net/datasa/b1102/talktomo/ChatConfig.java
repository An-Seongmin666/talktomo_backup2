package net.datasa.b1102.talktomo;

import net.datasa.b1102.talktomo.domain.dto.ChatDTO;
import net.datasa.b1102.talktomo.domain.dto.StatusDTO;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
public class ChatConfig {

    @MessageMapping("/chat.send/{roomId}") // 클라이언트가 "/app/chat.send"로 메시지를 보내면 이 메서드가 호출
    @SendTo("/topic/chat/{roomId}") // 메시지가 "/topic/chat/{roomId}"(모든 구독자)로 브로드캐스트됨
    public ChatDTO sendMessage(@Payload ChatDTO chatMessage,
                               @DestinationVariable String roomId) {
        // 여기서 메시지를 처리할 수 있습니다. 예: 데이터베이스에 저장 등
        return chatMessage; // 메시지를 그대로 반환하여 구독자에게 전송
    }

    // 클라이언트의 상태 업데이트를 처리하는 메서드
    @MessageMapping("/chat.status/{roomId}")
    @SendTo("/topic/status/{roomId}")
    public StatusDTO sendStatus(@Payload StatusDTO status,
                                @DestinationVariable String roomId) {
        return status;
    }
}
