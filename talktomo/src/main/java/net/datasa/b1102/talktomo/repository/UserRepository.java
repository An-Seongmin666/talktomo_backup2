package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 */
@Repository
public interface UserRepository extends JpaRepository<UserEntity, String> {
    /**
     * ✅ [신규] 특정 역할을 가진 모든 사용자를 조회하는 메소드.
     * 관리자에게 알람을 보낼 때 사용됩니다.
     * @param userRole 조회할 사용자 역할 (예: "admin")
     * @return 해당 역할을 가진 사용자 목록
     */
    List<UserEntity> findByUserRole(String userRole);

    /**
     * ✅ [추가] 특정 역할을 가진 사용자의 수를 계산합니다. (예: 'tutor' 수)
     * Spring Data JPA가 메소드 이름을 분석하여 자동으로 쿼리를 생성합니다.
     * @param userRole 조회할 사용자 역할 (예: "tutor", "student")
     * @return 해당 역할의 사용자 수
     */
    long countByUserRole(String userRole);

    /**
     * ✅ [추가] 지정된 기간 동안의 일별 가입자 수를 집계하는 JPQL 쿼리
     * @return [ [LocalDate, Long], [LocalDate, Long], ... ] 형태의 데이터를 반환합니다.
     */
    @Query("SELECT FUNCTION('DATE', u.joinTime) as joinDate, COUNT(u.userId) as count " +
            "FROM UserEntity u " +
            "WHERE u.joinTime BETWEEN :startDate AND :endDate " +
            "GROUP BY joinDate ORDER BY joinDate ASC")
    List<Object[]> countUsersByJoinDateBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    /**
     * ✅ [추가] 특정 날짜 이전에 가입한 모든 사용자의 수를 계산합니다.
     */
    long countByJoinTimeBefore(LocalDateTime date);

    /**
     * ✅ [추가] 특정 역할을 가지면서 특정 날짜 이전에 가입한 사용자 수를 계산합니다.
     * (예: 지난주까지의 튜터 수)
     */
    long countByUserRoleAndJoinTimeBefore(String userRole, LocalDateTime date);

    /**
     * ✅ [추가] 특정 기간 사이에 가입한 사용자 수를 계산합니다. (어제 가입자 수 계산용)
     */
    long countByJoinTimeBetween(LocalDateTime start, LocalDateTime end);
}
