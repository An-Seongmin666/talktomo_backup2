package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ScheduleRepository extends JpaRepository<ScheduleEntity, Integer> {

//    List<ScheduleEntity> findByScheduleSlot_Tutor_UserIdAndState(String tutorId, String state);

    // 학생 ID와 특정 상태 목록을 기준으로 데이터 삭제
    @Transactional
    void deleteByStudent_UserIdAndStateIn(String studentId, List<String> states);

    //튜터의 'completed' 가 아닌 모든 스케줄 조회
    List<ScheduleEntity> findByScheduleSlot_Tutor_UserIdAndStateIn(String tutorId, List<String> states);

    /**
     * 학생 ID를 기준으로 모든 수업 이력을 slot_id 내림차순(최신순)으로 조회합니다.
     * @param studentId 학생의 ID
     * @return 해당 학생의 모든 수업 목록
     */
    List<ScheduleEntity> findByStudentUserIdOrderBySlotIdDesc(String studentId);

    /**
     * 특정 튜터와 '완료' 상태의 수업을 진행한 모든 학생 목록을 중복 없이 조회합니다.
     * 'completed' 상태인 수업만 집계 대상에 포함합니다.
     *
     * @param tutorId 튜터의 ID
     * @return 해당 튜터와 수업을 완료한 학생 엔티티 목록
     */
    @Query("SELECT DISTINCT s.student FROM ScheduleEntity s " +
            "WHERE s.scheduleSlot.tutor.id = :tutorId AND s.state = 'completed'")
    List<UserEntity> findDistinctStudentsByTutorId(@Param("tutorId") String tutorId);

    /**
     * 특정 기간 동안 '완료'된 총 수업 수를 조회합니다.
     * 관리자 대시보드의 '오늘 완료된 수업 수'와 같은 단일 수치 통계에 사용됩니다.
     *
     * @param start 조회 시작 일시 (LocalDateTime)
     * @param end   조회 종료 일시 (LocalDateTime)
     * @return 기간 내 완료된 총 수업 수 (long)
     */
    @Query("SELECT COUNT(s) FROM ScheduleEntity s JOIN s.scheduleSlot ss " +
            "WHERE s.state = 'completed' AND ss.lessonTime BETWEEN :start AND :end")
    long countCompletedLessonsBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 특정 기간 동안 '완료'된 수업 수를 일자별로 그룹화하여 조회합니다.
     * 관리자 통계 페이지의 '수업 횟수 추이' 차트 데이터 생성에 사용됩니다.
     *
     * @param start 조회 시작 일시 (LocalDateTime)
     * @param end   조회 종료 일시 (LocalDateTime)
     * @return 일자별 수업 수 목록. 각 요소는 [날짜(java.sql.Date), 수업 수(Long)] 형태의 Object 배열입니다.
     */
    @Query("SELECT FUNCTION('DATE', ss.lessonTime), COUNT(s.slotId) FROM ScheduleEntity s JOIN s.scheduleSlot ss " +
            "WHERE s.state = 'completed' AND ss.lessonTime BETWEEN :start AND :end " +
            "GROUP BY FUNCTION('DATE', ss.lessonTime)")
    List<Object[]> countCompletedLessonsByDateBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // [추가] 학생 ID와 기간으로 승인된 수업을 시간순으로 조회
    @Query("SELECT s FROM ScheduleEntity s WHERE s.student.userId = :studentId AND s.state = 'approved' AND s.scheduleSlot.lessonTime BETWEEN :start AND :end ORDER BY s.scheduleSlot.lessonTime ASC")
    List<ScheduleEntity> findByStudentIdAndStateAndLessonTimeBetween(@Param("studentId") String studentId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // [추가] 튜터 ID와 기간으로 승인된 수업을 시간순으로 조회
    @Query("SELECT s FROM ScheduleEntity s WHERE s.scheduleSlot.tutor.userId = :tutorId AND s.state = 'approved' AND s.scheduleSlot.lessonTime BETWEEN :start AND :end ORDER BY s.scheduleSlot.lessonTime ASC")
    List<ScheduleEntity> findByTutorIdAndStateAndLessonTimeBetween(@Param("tutorId") String tutorId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

//    // ▼▼▼▼▼ [추가] 학생 ID와 상태를 기준으로 예정된 수업을 시간순으로 조회 ▼▼▼▼▼
//    @Query("SELECT s FROM ScheduleEntity s WHERE s.student.userId = :studentId AND s.state = :state ORDER BY s.scheduleSlot.lessonTime ASC")
//    List<ScheduleEntity> findByStudentIdAndStateSorted(@Param("studentId") String studentId, @Param("state") String state);

//    // ▼▼▼▼▼ [추가] 튜터 ID와 상태를 기준으로 예정된 수업을 시간순으로 조회 ▼▼▼▼▼
//    @Query("SELECT s FROM ScheduleEntity s WHERE s.scheduleSlot.tutor.userId = :tutorId AND s.state = :state ORDER BY s.scheduleSlot.lessonTime ASC")
//    List<ScheduleEntity> findByTutorIdAndStateSorted(@Param("tutorId") String tutorId, @Param("state") String state);

    // 병합용
    // [추가] 특정 튜터의 예약/대기중인 모든 스케줄의 시간을 조회하는 쿼리
    @Query("SELECT ss.lessonTime FROM ScheduleEntity s JOIN s.scheduleSlot ss WHERE ss.tutor.id = :tutorId AND (s.state = 'approved' OR s.state = 'pending')")
    List<LocalDateTime> findBookedTimesByTutorId(@Param("tutorId") String tutorId);

    // [추가] 특정 학생의 예약/대기중인 모든 스케줄의 시간을 조회하는 쿼리
    @Query("SELECT ss.lessonTime FROM ScheduleEntity s JOIN s.scheduleSlot ss WHERE s.student.id = :studentId AND (s.state = 'approved' OR s.state = 'pending')")
    List<LocalDateTime> findMyLessonTimesByStudentId(@Param("studentId") String studentId);

//
//    // 튜터 ID와 상태(state)로 스케줄 찾기
//    List<ScheduleEntity> findByScheduleSlot_Tutor_UserIdAndState(String tutorId, String state);

    /**
     * ✅ [수정] 학생의 스케줄을 조회할 때, 관련된 Slot과 Tutor 정보까지 'JOIN FETCH'로 한번에 가져옵니다.
     */
    @Query("SELECT s FROM ScheduleEntity s JOIN FETCH s.scheduleSlot ss JOIN FETCH ss.tutor WHERE s.student.userId = :studentId AND s.state = :state")
    List<ScheduleEntity> findSchedulesForStudent(@Param("studentId") String studentId, @Param("state") String state);


    // [추가] 특정 학생과 특정 튜터 사이의 스케줄을 '상태'로 찾는 메서드
    List<ScheduleEntity> findByStudent_UserIdAndScheduleSlot_Tutor_UserIdAndState(String studentId, String tutorId, String state);

    // [병합 수정] 튜터 ID와 상태(state)로 스케줄 찾기
    List<ScheduleEntity> findByScheduleSlot_Tutor_UserIdAndState(String tutorId, String state);

    // [병합 수정] 튜터 ID와 상태를 기준으로 예정된 수업을 시간순으로 조회
    @Query("SELECT s FROM ScheduleEntity s WHERE s.scheduleSlot.tutor.userId = :tutorId AND s.state = :state ORDER BY s.scheduleSlot.lessonTime ASC")
    List<ScheduleEntity> findByTutorIdAndStateSorted(@Param("tutorId") String tutorId, @Param("state") String state);

    List<ScheduleEntity> findByStudent_UserIdAndStateOrderByScheduleSlot_LessonTimeDesc(String studentId, String completed);

    // [병합 수정] 요청하신 findByScheduleSlot_Tutor_UserId 메서드를 추가합니다.
    List<ScheduleEntity> findByScheduleSlot_Tutor_UserId(String tutorId);

    @Query("SELECT s FROM ScheduleEntity s " +
            "JOIN FETCH s.student " +
            "JOIN FETCH s.scheduleSlot ss " +
            "JOIN FETCH ss.tutor t " +
            "WHERE t.userId = :tutorId " +
            "AND s.state = 'completed' " +     // ◀◀◀ 이 부분을 ss.status에서 s.state로 최종 수정했습니다.
            "AND ss.lessonTime < :now " +
            "ORDER BY ss.lessonTime DESC")
    List<ScheduleEntity> findCompletedSchedulesByTutorId(@Param("tutorId") String tutorId, @Param("now") LocalDateTime now);

// ...

    // [추가] 학생의 특정 월 스케줄 조회 (상태 구분 없이 모든 스케줄)
    List<ScheduleEntity> findByStudent_UserIdAndScheduleSlot_LessonTimeBetween(String studentId, LocalDateTime start, LocalDateTime end);

    // [추가] 튜터의 특정 월 스케줄 조회 (상태 구분 없이 모든 스케줄)
    List<ScheduleEntity> findByScheduleSlot_Tutor_UserIdAndScheduleSlot_LessonTimeBetween(String tutorId, LocalDateTime start, LocalDateTime end);

    // [추가] 특정 튜터와 학생 사이의 완료된 수업을 최신순으로 5건 조회
    @Query("SELECT s FROM ScheduleEntity s " +
            "WHERE s.scheduleSlot.tutor.userId = :tutorId AND s.student.userId = :studentId AND s.state = 'completed' " +
            "ORDER BY s.scheduleSlot.lessonTime DESC")
    List<ScheduleEntity> findRecentCompletedLessons(@Param("tutorId") String tutorId, @Param("studentId") String studentId, Pageable pageable);

    // [추가] 특정 튜터와 학생 사이의 완료된 수업 수를 계산
    long countByScheduleSlot_Tutor_UserIdAndStudent_UserIdAndState(String tutorId, String studentId, String state);

    // ▼▼▼▼▼ [이 부분을 수정 또는 추가하세요] ▼▼▼▼▼
    /**
     * 학생 ID와 'completed' 상태만으로 수업을 조회하는 쿼리입니다.
     * lessonTime 조건이 없어 시간이 미래인 수업도 가져올 수 있습니다.
     * @param studentId 학생 ID
     * @param state 수업 상태 (예: "completed")
     * @return ScheduleEntity 리스트
     */
    @Query("SELECT s FROM ScheduleEntity s WHERE s.student.userId = :studentId AND s.state = :state ORDER BY s.scheduleSlot.lessonTime DESC")
    List<ScheduleEntity> findCompletedSchedulesByStudentIdAndState(@Param("studentId") String studentId, @Param("state") String state);
    // ▲▲▲▲▲ [수정 또는 추가 완료] ▲▲▲▲▲

    // ▼▼▼▼▼ [튜터를 위한 새 메소드를 추가합니다] ▼▼▼▼▼
    /**
     * 튜터 ID와 'completed' 상태만으로 수업을 조회하는 쿼리입니다.
     * lessonTime 조건이 없어 시간이 미래인 수업도 가져올 수 있습니다.
     * @param tutorId 튜터 ID
     * @param state 수업 상태 (예: "completed")
     * @return ScheduleEntity 리스트
     */
    @Query("SELECT s FROM ScheduleEntity s " +
            "JOIN FETCH s.student " +
            "JOIN FETCH s.scheduleSlot ss " +
            "JOIN FETCH ss.tutor t " +
            "WHERE t.userId = :tutorId AND s.state = :state " +
            "ORDER BY ss.lessonTime DESC")
    List<ScheduleEntity> findCompletedSchedulesByTutorIdAndState(@Param("tutorId") String tutorId, @Param("state") String state);
    // ▲▲▲▲▲ [메소드 추가 완료] ▲▲▲▲▲
}
