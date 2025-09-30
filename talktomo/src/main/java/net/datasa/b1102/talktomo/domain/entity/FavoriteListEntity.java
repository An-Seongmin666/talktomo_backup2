package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 관심 튜터 저장 Entity
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "favoritelist")
public class FavoriteListEntity {
    @EmbeddedId
    private FavoriteListID favoriteListID;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("studentId") // FavoriteListId의 studentId 필드에 매핑
    @JoinColumn(name = "student_id")
    private UserEntity student;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("favoriteTutorId") // FavoriteListId의 favoriteTutorId 필드에 매핑
    @JoinColumn(name = "favorite_tutor_id")
    private UserEntity favoriteTutor;
}
