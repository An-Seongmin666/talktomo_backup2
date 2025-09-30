package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 블랙리스트 학생 저장 Entity
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "blacklist")
public class BlackListEntity {
    @EmbeddedId
    private BlackListID blackListID;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("tutorId") // BlacklistId의 tutorId 필드에 매핑
    @JoinColumn(name = "tutor_id")
    private UserEntity tutor;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("blackUserId") // BlacklistId의 blackUserId 필드에 매핑
    @JoinColumn(name = "black_user_id")
    private UserEntity blackUser;
}
