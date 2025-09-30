package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * CodeEntity 클래스의 복합키
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
@EqualsAndHashCode // 복합 키 비교를 위한 equals, hashCode 자동 생성
public class CodeID implements Serializable {
    @Column(name = "code_group",
            columnDefinition = "varchar(30) check (state in ('goal','subject','level','day','time'))")
    private String codeGroup;

    @Column(name = "code_detail", length = 30)
    private String codeDetail;
}
