package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageDTO<T> {
    private List<T> content;      // 현재 페이지의 데이터 목록
    private int currentPage;      // 현재 페이지 번호 (0부터 시작)
    private int totalPages;       // 전체 페이지 수
    private long totalElements;   // 전체 요소 수
    private boolean isFirst;      // 첫 페이지 여부
    private boolean isLast;       // 마지막 페이지 여부
}