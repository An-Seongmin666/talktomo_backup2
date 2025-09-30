package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.InfoEntity;
import net.datasa.b1102.talktomo.domain.entity.InfoID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface InfoRepository extends JpaRepository<InfoEntity, InfoID> {

    @Transactional
    void deleteByInfoID_UserIdAndInfoID_CodeGroup(String userId, String codeGroup);

    @Query("SELECT i FROM InfoEntity i WHERE i.infoID.userId = :userId")
    List<InfoEntity> findAllByUserId(@Param("userId") String userId);

    @Transactional
    void deleteByInfoID_UserId(String userId);

    @Transactional
    void deleteByInfoID_UserIdAndInfoID_CodeGroupIn(String userId, List<String> codeGroups);

    /**
     * 여러 튜터 ID와 여러 코드 그룹에 해당하는 모든 Info 정보를 조회하는 메소드 ▼▼▼▼▼
     * @param userIds 조회할 사용자(튜터) ID 목록
     * @param codeGroups 조회할 코드 그룹 목록 (예: "goal", "subject", "level")
     * @return 조건에 맞는 InfoEntity 목록
     */
    @Query("SELECT i FROM InfoEntity i WHERE i.infoID.userId IN :userIds AND i.infoID.codeGroup IN :codeGroups")
    List<InfoEntity> findByInfoID_UserIdInAndInfoID_CodeGroupIn(@Param("userIds") List<String> userIds, @Param("codeGroups") List<String> codeGroups);
}

