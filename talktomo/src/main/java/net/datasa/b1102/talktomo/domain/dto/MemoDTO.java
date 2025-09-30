package net.datasa.b1102.talktomo.domain.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 스케줄 메모 업데이트 요청을 위한 DTO
 */
@Data
@NoArgsConstructor
public class MemoDTO {
    private String memo;
}