package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlarmDTO {
    private String message; // 알람 메시지 내용
    private String type;    // 알람 종류 (SUCCESS, WARNING, INFO)
    private String url;     // 알람 클릭 시 이동할 URL
}