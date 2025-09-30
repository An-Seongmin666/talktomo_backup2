package net.datasa.b1102.talktomo.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 회원 정보(공통) Entity
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class) // 저장, 수정 시간 처리 Annotation
@Entity
@Table(name = "user")
public class UserEntity {
    @Id
    @Column(name = "user_id", length = 30)
    String userId;

    @Column(name = "password", nullable = false, length = 254)
    String password;

    @Column(name = "user_role", nullable = false, columnDefinition = "varchar(30) default 'student' check (user_role in ('student', 'tutor', 'admin'))")
    String userRole;

    @Column(name = "state", nullable = false, columnDefinition = "varchar(30) default 'active' check (state in ('active', 'banned', 'sleep', 'deleted'))")
    String state;

    @Column(name = "email", length = 100, nullable = false)
    String email;

    @Column(name = "name", length = 30, nullable = false)
    String name;

    @Column(name = "gender", nullable = false, columnDefinition = "varchar(30) check (state in ('male', 'female'))")
    String gender;

    @CreatedDate // 저장 시간 처리 Annotation
    @Column(name = "join_time", columnDefinition = "timestamp default current_timestamp")
    private LocalDateTime joinTime;

    // Student, Tutor 와의 일대일 관계 매핑
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private StudentEntity student;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private TutorEntity tutor;

    // FavoriteList, BlackList 와의 일대다 관계 매핑
    // 내가 즐겨찾기한 튜터 목록 (나는 학생)
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<FavoriteListEntity> favoriteTutors = new ArrayList<>();

    // 나를 즐겨찾기한 학생 목록 (나는 튜터)
    @OneToMany(mappedBy = "favoriteTutor", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<FavoriteListEntity> favoritedByStudents = new ArrayList<>();

    // 내가 블랙리스트에 추가한 유저 목록 (나는 튜터)
    @OneToMany(mappedBy = "tutor", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<BlackListEntity> blacklist = new ArrayList<>();

    // 나를 블랙리스트에 추가한 튜터 목록 (나는 블랙된 유저)
    @OneToMany(mappedBy = "blackUser", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<BlackListEntity> blacklistedByTutors = new ArrayList<>();

    // 내가 튜터일 때 받은 리뷰 목록
    @OneToMany(mappedBy = "tutor")
    private List<ReviewEntity> reviews = new ArrayList<>();

    //사용자가 선택한 Info 목록을 참조하기 위한 양방향 관계 설정.
    //User 엔티티의 생명주기를 Info 엔티티가 따라가도록 Cascade 옵션을 설정합니다.
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<InfoEntity> infos = new ArrayList<>();

    // toString 메서드 재정의(탈퇴 기능 실행시 id 정보를 가져올 때 발생하는 오류 해결 용)
    @Override
    public String toString() {
        return "UserEntity{" +
                "userId='" + userId + '\'' +
                ", userRole='" + userRole + '\'' +
                ", state='" + state + '\'' +
                ", email='" + email + '\'' +
                ", name='" + name + '\'' +
                ", gender='" + gender + '\'' +
                '}';
    }


}

