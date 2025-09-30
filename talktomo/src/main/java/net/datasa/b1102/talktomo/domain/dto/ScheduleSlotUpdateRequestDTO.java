package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleSlotUpdateRequestDTO {
    private String date; // "YYYY-MM-DD" 형식의 날짜 문자열
    private List<Integer> hours; // [ 9, 10, 14, 15 ] 와 같이 선택된 시간 목록
}