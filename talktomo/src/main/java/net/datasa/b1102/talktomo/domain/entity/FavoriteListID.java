package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * FavoriteListEntity 클래스의 복합키
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
@EqualsAndHashCode // 복합 키 비교를 위한 equals, hashCode 자동 생성
public class FavoriteListID implements Serializable {
    @Column(name = "student_id")
    private String studentId;

    @Column(name = "favorite_tutor_id")
    private String favoriteTutorId;
}
