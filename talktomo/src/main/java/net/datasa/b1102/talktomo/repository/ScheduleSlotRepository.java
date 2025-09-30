package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.ScheduleSlotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ScheduleSlotRepository extends JpaRepository<ScheduleSlotEntity, Integer> {

//    /**
//     * 특정 튜터의 특정 기간 사이의 모든 스케줄 슬롯을 조회합니다.
//     * @param tutorId 튜터 ID
//     * @param start 조회 시작 시간
//     * @param end 조회 종료 시간
//     * @return ScheduleSlotEntity 리스트
//     */
//    List<ScheduleSlotEntity> findByTutor_UserIdAndLessonTimeBetween(String tutorId, LocalDateTime start, LocalDateTime end);


//    /**
//     * 특정 튜터의 특정 기간 사이의 모든 스케줄 슬롯을 삭제합니다.
//     * @param tutorId 튜터 ID
//     * @param start 삭제 시작 시간
//     * @param end 삭제 종료 시간
//     */
//    @Transactional
//    void deleteByTutor_UserIdAndLessonTimeBetween(String tutorId, LocalDateTime start, LocalDateTime end);

    /**
     * 특정 튜터의 모든 수업 가능 시간 정보를 조회합니다.
     * @param tutorId 튜터 ID
     * @return 해당 튜터의 ScheduleSlotEntity 리스트
     */
    List<ScheduleSlotEntity> findAllByTutor_UserId(String tutorId);

    /**
     * 만료되고 예약되지 않은 스케줄 슬롯을 삭제하는 쿼리 추가
     * @param currentTime 현재 시간
     * @return 삭제된 행(row)의 수
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM ScheduleSlotEntity s WHERE s.lessonTime < :currentTime AND s.isAvailable = 1")
    int deleteExpiredAndAvailableSlots(@Param("currentTime") LocalDateTime currentTime);

    // 주어진 slotId 목록에 대해 is_available 상태를 1로 업데이트
    @Modifying
    @Transactional
    @Query("UPDATE ScheduleSlotEntity ss SET ss.isAvailable = 1 WHERE ss.slotId IN :slotIds")
    void updateIsAvailableToTrue(@Param("slotIds") List<Integer> slotIds);

    // 특정 튜터의 슬롯 중, schedule 테이블에 존재하지 않는 슬롯만 삭제
    @Modifying
    @Transactional
    @Query("DELETE FROM ScheduleSlotEntity ss WHERE ss.tutor.userId = :tutorId AND NOT EXISTS (SELECT s FROM ScheduleEntity s WHERE s.slotId = ss.slotId)")
    void deleteUnscheduledSlotsByTutorId(@Param("tutorId") String tutorId);

    @Query("SELECT FUNCTION('DATE', ss.lessonTime), COUNT(ss) FROM ScheduleSlotEntity ss " +
            "WHERE ss.lessonTime BETWEEN :start AND :end " +
            "GROUP BY FUNCTION('DATE', ss.lessonTime)")
    List<Object[]> countSlotsByDateBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    //병합용
    // JPQL을 사용하여 isAvailable 필드를 직접 참조하므로 명명 규칙 충돌이 발생하지 않습니다.
    @Query("SELECT s FROM ScheduleSlotEntity s WHERE s.tutor.userId = :tutorId AND s.isAvailable = 1")
    List<ScheduleSlotEntity> findAvailableSlotsByTutorId(@Param("tutorId") String tutorId);

    // 튜터 ID로 모든 슬롯을 찾는 메서드
    List<ScheduleSlotEntity> findByTutor_UserId(String tutorId);

    // 특정 튜터의 특정 기간 사이의 모든 스케줄 슬롯을 찾는 메서드
    List<ScheduleSlotEntity> findByTutor_UserIdAndLessonTimeBetween(String tutorId, LocalDateTime start, LocalDateTime end);

    // 특정 튜터의 특정 월에 가능한(is_available=true) 스케줄 슬롯을 찾는 메서드
    @Query("SELECT s FROM ScheduleSlotEntity s WHERE s.tutor.userId = :tutorId AND s.isAvailable = 1 AND s.lessonTime BETWEEN :startOfMonth AND :endOfMonth")
    List<ScheduleSlotEntity> findAvailableSlotsByTutorIdAndMonth(@Param("tutorId") String tutorId, @Param("startOfMonth") LocalDateTime startOfMonth, @Param("endOfMonth") LocalDateTime endOfMonth);

    // [병합 수정] 특정 튜터의 예약되지 않은(unbooked) 슬롯만 조회하는 메서드 추가
    @Query("SELECT ss FROM ScheduleSlotEntity ss " +
            "WHERE ss.tutor.userId = :tutorId " +
            "AND ss.lessonTime BETWEEN :start AND :end " +
            "AND NOT EXISTS (SELECT s FROM ScheduleEntity s WHERE s.slotId = ss.slotId)")
    List<ScheduleSlotEntity> findUnbookedSlotsByTutorAndDateRange(
            @Param("tutorId") String tutorId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

}
