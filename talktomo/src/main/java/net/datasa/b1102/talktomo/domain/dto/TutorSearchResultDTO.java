package net.datasa.b1102.talktomo.domain.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

// 검색 결과에 보여줄 튜터 정보를 담는 DTO
@Data
@NoArgsConstructor
public class TutorSearchResultDTO {
    private String tutorId;
    private String name;
    private String profileThumbFileName;
    private String introduction;
    private Integer budget;
    private Double averageRating; // 튜터 평균 별점
    // ▼▼▼▼▼ [추가] 튜터의 학습 관련 태그를 담을 리스트 ▼▼▼▼▼
    private List<String> tags;
}
