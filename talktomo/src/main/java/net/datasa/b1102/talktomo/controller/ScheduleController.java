package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.*;
import net.datasa.b1102.talktomo.security.AuthenticatedUser;
import net.datasa.b1102.talktomo.service.ScheduleService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

//    /** 0924asm 결제 모듈 테스트로 잠시 주석처리
//     * 학생의 수업 신청 요청을 처리하는 API
//     * @param scheduleDTO 신청 정보 (slotId, fromStudentMessage 등)
//     * @param userDetails 현재 로그인한 사용자 정보
//     * @return 처리 결과
//     */
//    @PostMapping("/apply")
//    public ResponseEntity<String> applyForLesson(@RequestBody ScheduleDTO scheduleDTO, @AuthenticationPrincipal UserDetails userDetails) {
//
//        // DTO에 현재 로그인한 학생의 ID를 설정
//        scheduleDTO.setStudentId(userDetails.getUsername());
//
//        try {
//            scheduleService.applyForLesson(scheduleDTO);
//            return ResponseEntity.ok("수업 신청이 성공적으로 완료되었습니다. 튜터의 승인을 기다려주세요.");
//        } catch (Exception e) {
//            return ResponseEntity.badRequest().body(e.getMessage());
//        }
//    }

    /**
     * [병합 수정] 튜터의 수업 신청 처리(승인/거절) 요청을 처리하는 API (기존 로직 복원)
     * mainTutor.html의 요청 카드에서 사용됩니다.
     */
    @PostMapping("/{slotId}/process")
    public ResponseEntity<String> processScheduleRequest(
            @PathVariable("slotId") Integer slotId,
            @RequestBody ScheduleUpdateDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            scheduleService.processScheduleRequest(slotId, dto.getState(), dto.getFromTutorMessage(), userDetails.getUsername());
            String message = "approved".equals(dto.getState()) ? "수업을 승인했습니다." : "수업을 거절했습니다.";
            return ResponseEntity.ok(message);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // 병합 with kje
    /**
     * [병합 수정] 튜터용 대시보드 스케줄 조회 API (신규 로직 반영)
     * mainTutor.html의 캘린더에서 사용됩니다.
     */
    // [병합 수정] 튜터 대시보드 로딩 시 '예정된' 스케줄만 조회하도록 API 분리
    @GetMapping("/tutor/upcoming")
    public List<LessonDTO> getTutorUpcomingSchedules(@AuthenticationPrincipal AuthenticatedUser user) {
        String tutorId = user.getId();
        return scheduleService.getUpcomingSchedulesForTutor(tutorId);
    }

    // [병합 수정] 튜터 스케줄 관리 모달에서 '모든' 스케줄을 조회
    @GetMapping("/tutor/all")
    public List<LessonDTO> getTutorAllSchedules(@AuthenticationPrincipal AuthenticatedUser user) {
        String tutorId = user.getId();
        return scheduleService.getAllSchedulesForTutor(tutorId);
    }

    /**
     * [병합 수정] 튜터 프로필 페이지의 스케줄 데이터를 제공하는 API (신규 로직 반영)
     * tutor_profile.html의 캘린더에서 사용됩니다.
     */
    @GetMapping("/tutor-profile/{tutorId}")
    public ResponseEntity<TutorScheduleDTO> getTutorProfileSchedules(
            @PathVariable String tutorId,
            @AuthenticationPrincipal UserDetails user) {
        // [병합 수정] 비로그인 사용자도 프로필을 볼 수 있도록 null 체크 추가
        String studentId = (user != null) ? user.getUsername() : null;
        TutorScheduleDTO scheduleData = scheduleService.getSchedulesForTutorProfile(tutorId, studentId);
        return ResponseEntity.ok(scheduleData);
    }

    /**
     * [추가] 특정 튜터의 오늘 예정된 수업 목록을 가져오는 API
     * 프론트엔드의 404 오류를 해결하기 위해 추가합니다.
     */
    @GetMapping("/tutor/{tutorId}/today-upcoming")
    public ResponseEntity<?> getTodayUpcomingLessons(
            @PathVariable String tutorId) {

        // TODO: ScheduleService에 해당 기능을 구현해야 합니다.
        // List<LessonDTO> upcomingLessons = scheduleService.getTodayUpcomingLessons(tutorId);
        // return ResponseEntity.ok(upcomingLessons);

        // 우선 404 오류를 해결하기 위해 임시로 빈 리스트를 반환합니다.
        return ResponseEntity.ok(Collections.emptyList());
    }


//    // 학생이 튜터에게 수업을 신청하는 API(승인요청)
//    @PostMapping("/schedules/request")
//    public ResponseEntity<String> requestSchedule(
//            @RequestBody LessonRequestDTO requestdto,
//            @AuthenticationPrincipal UserDetails user) {
//
//        String studentId = user.getUsername();
//        scheduleService.createScheduleRequest(studentId, requestdto);
//        return ResponseEntity.ok("스케줄 요청이 성공적으로 전송되었습니다.");
//    }

    /**
     * [추가] 특정 월의 스케줄 데이터를 조회하는 API 엔드포인트
     * @param year 조회할 연도
     * @param month 조회할 월
     * @param user 현재 로그인한 사용자 정보
     * @return 해당 월의 스케줄 DTO 리스트
     */
    @GetMapping("/monthly")
    public ResponseEntity<List<LessonDTO>> getMonthlySchedules(
            @RequestParam("year") int year,
            @RequestParam("month") int month,
            @AuthenticationPrincipal AuthenticatedUser user) {

        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        String userId = user.getId();
        String userRole = user.getUserRole();
        List<LessonDTO> schedules = scheduleService.getSchedulesForMonth(year, month, userId, userRole);
        return ResponseEntity.ok(schedules);
    }

    /**
     * [수정] 학생 대시보드 초기 로딩 API
     * 이제 현재 달의 데이터만 반환합니다.
     */
    @GetMapping("/student")
    public ResponseEntity<List<LessonDTO>> getStudentSchedules(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) {
            return ResponseEntity.status(401).body(Collections.emptyList());
        }
        String studentId = user.getId();
        List<LessonDTO> schedules = scheduleService.getSchedulesForStudentDashboard(studentId);
        return ResponseEntity.ok(schedules);
    }

    /**
     * [수정] 튜터 대시보드 초기 로딩 API
     * 이제 현재 달의 데이터만 반환합니다.
     */
    @GetMapping("/tutor")
    public ResponseEntity<List<LessonDTO>> getTutorSchedules(@AuthenticationPrincipal AuthenticatedUser user) {
        String tutorId = user.getId();
        List<LessonDTO> schedules = scheduleService.getAllSchedulesForTutorDashboard(tutorId);
        return ResponseEntity.ok(schedules);
    }

    /**
     * 학생용 메모를 저장/수정하는 API 엔드포인트
     * @param slotId 대상 스케줄 ID
     * @param memoDTO 저장할 메모 내용
     * @param user 현재 로그인한 사용자
     * @return 성공 응답
     */
    @PutMapping("/{slotId}/memo/student")
    public ResponseEntity<Void> updateStudentMemo(
            @PathVariable("slotId") Integer slotId,
            @RequestBody MemoDTO memoDTO,
            @AuthenticationPrincipal AuthenticatedUser user) {

        scheduleService.updateStudentMemo(slotId, memoDTO.getMemo(), user.getId());
        return ResponseEntity.ok().build();
    }

    /**
     * 튜터용 메모를 저장/수정하는 API 엔드포인트
     * @param slotId 대상 스케줄 ID
     * @param memoDTO 저장할 메모 내용
     * @param user 현재 로그인한 사용자
     * @return 성공 응답
     */
    @PutMapping("/{slotId}/memo/tutor")
    public ResponseEntity<Void> updateTutorMemo(
            @PathVariable("slotId") Integer slotId,
            @RequestBody MemoDTO memoDTO,
            @AuthenticationPrincipal AuthenticatedUser user) {

        scheduleService.updateTutorMemo(slotId, memoDTO.getMemo(), user.getId());
        return ResponseEntity.ok().build();
    }

    /**
     * [추가] 수업 취소 요청을 처리하는 API
     */
    @DeleteMapping("/{slotId}")
    public ResponseEntity<String> cancelSchedule(
            @PathVariable("slotId") Integer slotId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        try {
            scheduleService.cancelSchedule(slotId, user.getId(), user.getUserRole());
            return ResponseEntity.ok("수업이 성공적으로 취소되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
