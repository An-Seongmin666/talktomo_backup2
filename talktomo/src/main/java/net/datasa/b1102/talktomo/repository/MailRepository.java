package net.datasa.b1102.talktomo.repository;

import jakarta.transaction.Transactional;
import net.datasa.b1102.talktomo.domain.entity.MailEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MailRepository extends JpaRepository<MailEntity, Integer> {

    // ✅ [신규] 받은 개인 쪽지함 (피드백 제외)
    @Query("SELECT m FROM MailEntity m WHERE m.receiverUser.userId = :userId AND m.type = 'normal' AND m.title NOT LIKE '[수업 피드백]%' AND m.stateReceiver IN :states ORDER BY m.timeSend DESC")
    Page<MailEntity> findInboxMessages(@Param("userId") String userId, @Param("states") List<Byte> states, Pageable pageable);

    // ❌ [삭제] 과거 피드백만 찾던 이 메소드는 이제 사용하지 않습니다.
    // @Query("SELECT m FROM MailEntity m WHERE m.receiverUser.userId = :userId AND m.type = 'normal' AND m.title LIKE '[수업 피드백]%' AND m.stateReceiver IN :states ORDER BY m.timeSend DESC")
    // Page<MailEntity> findFeedbackMessages(@Param("userId") String userId, @Param("states") List<Byte> states, Pageable pageable);

    // ✅ [신규] 모든 피드백 쪽지를 찾는 강화된 메소드
    // type이 'feedback'이거나, 또는 type이 'normal'이면서 제목이 피드백인 경우 모두 조회
    @Query("SELECT m FROM MailEntity m WHERE m.receiverUser.userId = :userId AND m.stateReceiver IN :states AND " +
            "(m.type = 'feedback' OR (m.type = 'normal' AND m.title LIKE '[수업 피드백]%')) " +
            "ORDER BY m.timeSend DESC")
    Page<MailEntity> findAllFeedbackMessages(@Param("userId") String userId, @Param("states") List<Byte> states, Pageable pageable);

    // 관리자 메시지 조회
    Page<MailEntity> findByReceiverUser_UserIdAndTypeAndStateReceiverInOrderByTimeSendDesc(String userId, String type, List<Byte> states, Pageable pageable);

    // 보낸 쪽지함 조회
    Page<MailEntity> findBySenderUser_UserIdAndTypeAndStateSenderOrderByTimeSendDesc(String userId, String type, byte state, Pageable pageable);

    // ❌ [삭제] 기존의 잘못된 카운트 메소드
    // long countByReceiverUser_UserIdAndStateReceiver(String userId, byte stateReceiver);

    /**
     * ✅ [수정] 안 읽은 쪽지 개수를 정확하게 세는 메소드
     * '보관' 상태이면서 '읽은 시간'이 기록되지 않은 쪽지를 카운트합니다.
     */
    long countByReceiverUser_UserIdAndStateReceiverAndTimeReadIsNull(String userId, byte stateReceiver);

    /**
     * 특정 사용자가 보낸 모든 쪽지를 삭제합니다.
     */
    @Transactional
    void deleteAllBySenderUser_UserId(String userId);

    /**
     * 특정 사용자가 받은 모든 쪽지를 삭제합니다.
     */
    @Transactional
    void deleteAllByReceiverUser_UserId(String userId);

    // ✅ [추가] 여러 타입(type)과 상태(stateReceiver)를 동시에 조회하기 위한 메소드
    Page<MailEntity> findByReceiverUser_UserIdAndTypeInAndStateReceiverInOrderByTimeSendDesc(
            String userId, List<String> types, List<Byte> states, Pageable pageable);

    // ✅ [신규] 받은 쪽지 중 휴지통에 있는 쪽지 조회 (타입 구분 없이)
    Page<MailEntity> findByReceiverUser_UserIdAndStateReceiverOrderByTimeSendDesc(String userId, byte stateReceiver, Pageable pageable);

}