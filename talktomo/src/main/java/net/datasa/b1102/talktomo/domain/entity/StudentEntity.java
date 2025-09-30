package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "student")
public class StudentEntity {

    @Id
    @Column(name = "student_id", length = 30)
    private String studentId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId // 이 어노테이션은 user 필드의 ID를 studentId의 값으로 사용하라고 JPA에게 알려줍니다.
    @JoinColumn(name = "student_id")
    private UserEntity user;

    @Column(nullable = false)
    private String language;

    @Column(name = "language_other", columnDefinition = "TINYINT(1)", nullable = false)
    private boolean languageOther;

    @Column(name = "budget_top", nullable = false)
    private Integer budgetTop;

    @Column(name = "budget_bottom", nullable = false)
    private Integer budgetBottom;
}
