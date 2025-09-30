package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * BlackListEntity 클래스의 복합키
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
@EqualsAndHashCode // 복합 키 비교를 위한 equals, hashCode 자동 생성
public class BlackListID implements Serializable {

    @Column(name = "tutor_id")
    private String tutorId;

    @Column(name = "black_user_id")
    private String blackUserId;
}
