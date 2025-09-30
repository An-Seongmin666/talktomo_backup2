package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.BlackListEntity;
import net.datasa.b1102.talktomo.domain.entity.BlackListID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface BlackListRepository extends JpaRepository<BlackListEntity, BlackListID> {
    List<BlackListEntity> findByTutor_UserId(String tutorId);

    /**
     * tutorId를 기준으로 모든 블랙리스트 데이터를 삭제합니다. (사용자가 튜터일 때)
     * @param tutorId 튜터 ID
     */
    @Transactional
    void deleteByBlackListID_TutorId(String tutorId);

    /**
     * blackUserId를 기준으로 모든 블랙리스트 데이터를 삭제합니다. (사용자가 학생일 때)
     * @param blackUserId 블랙리스트에 등록된 사용자 ID
     */
    @Transactional
    void deleteByBlackListID_BlackUserId(String blackUserId);
}
