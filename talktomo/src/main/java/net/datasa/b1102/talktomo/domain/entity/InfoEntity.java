package net.datasa.b1102.talktomo.domain.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 검색용 회원 정보 Entity
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "info")
public class InfoEntity {
    @EmbeddedId
    private InfoID infoID;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId") // InfoId의 userId 필드를 이 연관관계에 매핑
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
            @JoinColumn(name = "code_group", referencedColumnName = "code_group", insertable = false, updatable = false),
            @JoinColumn(name = "code_detail", referencedColumnName = "code_detail", insertable = false, updatable = false)
    })
    private CodeEntity code;
}
