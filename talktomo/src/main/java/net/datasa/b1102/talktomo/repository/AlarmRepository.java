package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.AlarmEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlarmRepository extends JpaRepository<AlarmEntity, Integer> {

    List<AlarmEntity> findByUserAndIsReadFalseOrderByCreatedAtAsc(UserEntity user);

    /**
     * ✅ [신규] 특정 사용자의 모든 알람을 최신순으로 조회합니다.
     */
    List<AlarmEntity> findByUserOrderByCreatedAtDesc(UserEntity user);
}