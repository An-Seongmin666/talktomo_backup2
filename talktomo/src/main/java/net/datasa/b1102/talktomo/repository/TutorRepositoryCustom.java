package net.datasa.b1102.talktomo.repository;

import jakarta.persistence.Tuple;
import net.datasa.b1102.talktomo.domain.dto.SearchCriteriaDTO;
import net.datasa.b1102.talktomo.domain.entity.TutorEntity;
import java.util.List;

public interface TutorRepositoryCustom {
    List<Tuple> searchByCriteria(SearchCriteriaDTO criteria, String sort);

    // 언어와 평점을 기준으로 추천 튜터 조회
    List<Tuple> findRecommendedTutors(String language);

    // [추가] ID 목록으로 튜터 정보와 평점을 조회하는 메서드
    List<Tuple> findTutorsWithRatingsByIds(List<String> tutorIds);


}