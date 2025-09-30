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
@Table(name = "tutor")
public class TutorEntity {

    @Id
    @Column(name = "tutor_id", length = 30)
    private String tutorId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId // user 필드의 ID를 tutorId의 값으로 사용합니다.
    @JoinColumn(name = "tutor_id")
    private UserEntity user;

    @Column(name = "profile_original_name")
    private String profileOriginalName;

    @Column(name = "profile_file_name")
    private String profileFileName;

    @Column(name = "profile_thumb_file_name")
    private String profileThumbFileName; // 프로필 이미지 썸네일 파일명 (추가)

    @Column(name = "certification_original_name")
    private String certificationOriginalName;

    @Column(name = "certification_file_name")
    private String certificationFileName;

    @Column(name = "language", nullable = false)
    private String language;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String introduction;

    @Column(name = "language_available", columnDefinition = "TINYINT(1)", nullable = false)
    private boolean languageAvailable;

    @Column(name = "budget")
    private Integer budget;

    @Column(nullable = false)
    private String approval;

    // ✅ [추가] 변경 요청 데이터를 저장할 전용 컬럼
    // TEXT 타입으로 지정하여 긴 JSON 문자열도 저장 가능하게 합니다.
    @Column(name = "pending_changes", columnDefinition = "TEXT")
    private String pendingChanges;


}
