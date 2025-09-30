package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.ScheduleSlotDTO;
import net.datasa.b1102.talktomo.domain.dto.ScheduleSlotUpdateRequestDTO;
import net.datasa.b1102.talktomo.service.ScheduleSlotService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/schedule")
@RequiredArgsConstructor
public class ScheduleSlotController {

    private final ScheduleSlotService scheduleSlotService;

//    /**
//     * 특정 날짜에 로그인된 튜터의 수업 가능 시간 목록을 조회하는 API
//     * @param dateStr 조회할 날짜 (YYYY-MM-DD)
//     * @param userDetails 현재 로그인한 사용자 정보
//     * @return 시간(hour) 리스트
//     */
//    @GetMapping("/slots")
//    public ResponseEntity<List<Integer>> getTutorSlots(
//            @RequestParam("date") String dateStr,
//            @AuthenticationPrincipal UserDetails userDetails) {
//
//        String tutorId = userDetails.getUsername();
//        LocalDate date = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
//        List<Integer> slots = scheduleSlotService.getTutorSlotsForDate(tutorId, date);
//        return ResponseEntity.ok(slots);
//    }

//    /**
//     * 로그인된 튜터의 수업 가능 시간을 업데이트하는 API
//     * @param requestDTO 업데이트할 날짜와 시간 정보
//     * @param userDetails 현재 로그인한 사용자 정보
//     * @return 성공 메시지
//     */
//    @PostMapping("/slots")
//    public ResponseEntity<String> updateTutorSlots(
//            @RequestBody ScheduleSlotUpdateRequestDTO requestDTO,
//            @AuthenticationPrincipal UserDetails userDetails) {
//
//        String tutorId = userDetails.getUsername();
//        scheduleSlotService.updateTutorSlots(tutorId, requestDTO);
//        return ResponseEntity.ok("스케줄이 성공적으로 업데이트되었습니다.");
//    }

//    /**
//     * (참고) 튜터 캘린더에 학생이 신청하여 확정된 수업을 표시하기 위한 API 예시
//     * 실제 구현 시 ScheduleService에서 관련 로직을 작성해야 합니다.
//     */
//    @GetMapping("/tutor-confirmed")
//    public ResponseEntity<?> getTutorConfirmedSchedules(@AuthenticationPrincipal UserDetails userDetails) {
//        // TODO: ScheduleService를 통해 로그인한 튜터의 'approved' 상태인 Schedule 목록을 조회하는 로직 구현
//        return ResponseEntity.ok().build(); // 임시로 빈 응답 반환
//    }

    //병합용
//    /**
//     * [수정] 튜터의 특정 주에 대한 스케줄 슬롯을 반환하고, 없으면 생성하는 API
//     * @param startDate 조회할 주의 시작 날짜 (프론트엔드에서 제공)
//     * @param user 현재 로그인한 사용자 정보
//     * @return 해당 주의 스케줄 슬롯 DTO 리스트
//     */
//    @GetMapping("/slots")
//    public ResponseEntity<List<ScheduleSlotDTO>> getTutorSlotsForWeek(
//            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @AuthenticationPrincipal UserDetails user) {
//        String tutorId = user.getUsername();
//        LocalDate endDate = startDate.plusDays(6); // 주의 마지막 날짜 계산
//        List<ScheduleSlotDTO> slots = scheduleSlotService.getAndCreateSlotsByTutorForDateRange(tutorId, startDate, endDate);
//        return ResponseEntity.ok(slots);
//    }
//
//    /**
//     * 튜터가 자신의 수업 가능 여부를 업데이트하는 API (기존과 동일)
//     */
//    @PostMapping("/slots/availability")
//    public ResponseEntity<Void> updateSlotAvailability(
//            @RequestBody ScheduleSlotDTO slotDto,
//            @AuthenticationPrincipal UserDetails user) {
//
//        String tutorId = user.getUsername();
//        scheduleSlotService.updateAvailability(slotDto, tutorId);
//        return ResponseEntity.ok().build();
//    }
//
//    /**
//     * 여러 스케줄 슬롯의 가능 여부를 한 번에 업데이트하는 API (기존과 동일)
//     */
//    @PostMapping("/slots/availability/batch")
//    public ResponseEntity<Void> updateSlotAvailabilityBatch(
//            @RequestBody List<ScheduleSlotDTO> slotDtos,
//            @AuthenticationPrincipal UserDetails user) {
//
//        String tutorId = user.getUsername();
//        scheduleSlotService.updateAvailabilityBatch(slotDtos, tutorId);
//        return ResponseEntity.ok().build();
//    }

    /**
     * [병합 수정] 튜터의 특정 주에 대한 '이미 생성된' 스케줄 슬롯만 반환하는 API
     * mainTutor.html의 관리 모달에서 사용됩니다.
     */
    @GetMapping("/slots")
    public ResponseEntity<List<ScheduleSlotDTO>> getTutorSlotsForWeek(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @AuthenticationPrincipal UserDetails user) {
        String tutorId = user.getUsername();
        LocalDate endDate = startDate.plusDays(6);
        List<ScheduleSlotDTO> slots = scheduleSlotService.getSlotsByTutorForDateRange(tutorId, startDate, endDate);
        return ResponseEntity.ok(slots);
    }

    /**
     * [병합 수정] 한 주 단위의 스케줄을 통째로 업데이트(생성/삭제)하는 API
     * mainTutor.html의 관리 모달에서 '변경사항 확정' 시 호출됩니다.
     */
    @PostMapping("/slots/week")
    public ResponseEntity<Void> updateWeeklySlots(
            @RequestBody Map<String, List<Integer>> weeklySchedule,
            @AuthenticationPrincipal UserDetails user) {

        String tutorId = user.getUsername();
        scheduleSlotService.updateWeeklySlots(tutorId, weeklySchedule);
        return ResponseEntity.ok().build();
    }
}
