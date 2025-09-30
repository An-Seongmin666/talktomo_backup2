package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.TutorEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TutorRepository extends JpaRepository<TutorEntity, String>, TutorRepositoryCustom {
    /**
     * 주어진 'approval' 상태 목록에 해당하는 모든 튜터를 조회합니다.
     * 예: 'apply_request', 'edit_request' 상태인 튜터 목록 조회
     */
    List<TutorEntity> findByApprovalIn(List<String> approvalStatuses);

    /**
     * ✅ [추가] 주어진 'approval' 상태와 일치하는 모든 튜터를 조회합니다.
     * AdminService에서 신규 신청과 수정 요청을 분리하기 위해 추가되었습니다.
     */
    List<TutorEntity> findByApproval(String approvalStatus);

    /**
     * ✅ [추가] 특정 승인 상태에 있는 튜터의 수를 계산합니다. (예: 신규 신청 'apply_request' 수)
     * @param approval 조회할 승인 상태 문자열
     * @return 해당 상태의 튜터 수
     */
    long countByApproval(String approval);
}
