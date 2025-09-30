package net.datasa.b1102.talktomo.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 튜터의 학생층(성별, 연령대) 통계 데이터를 담는 DTO
 */
@Data
@Builder
public class StudentDemographicsDTO {

    /**
     * 성별 비율 데이터
     * Key: "male", "female"
     * Value: 해당 성별의 학생 수 (Long)
     */
    private Map<String, Long> genderRatio;

    /**
     * 연령대별 비율 데이터
     * Key: "10대", "20대", "30대", "40대", "50대 이상"
     * Value: 해당 연령대의 학생 수 (Long)
     */
    private Map<String, Long> ageGroupRatio;
}