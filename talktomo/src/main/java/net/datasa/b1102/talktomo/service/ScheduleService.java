package net.datasa.b1102.talktomo.service;

import lombok.*;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.dto.*;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.domain.entity.ScheduleSlotEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.ScheduleRepository;
import net.datasa.b1102.talktomo.repository.ScheduleSlotRepository;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import com.stripe.exception.StripeException;

@Slf4j
@Service
@Transactional
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final UserRepository userRepository;
    private final AlarmService alarmService;
    private final PaymentService paymentService;

    public ScheduleService(ScheduleRepository scheduleRepository, ScheduleSlotRepository scheduleSlotRepository, UserRepository userRepository, AlarmService alarmService, @Lazy PaymentService paymentService) {
        this.scheduleRepository = scheduleRepository;
        this.scheduleSlotRepository = scheduleSlotRepository;
        this.userRepository = userRepository;
        this.alarmService = alarmService;
        this.paymentService = paymentService;
    }


    // 특정 튜터의 'pending' 상태인 스케줄 목록을 가져오는 메서드
    @Transactional(readOnly = true)
    public List<ScheduleEntity> getPendingSchedulesForTutor(String tutorId) {
        return scheduleRepository.findByScheduleSlot_Tutor_UserIdAndState(tutorId, "pending");
    }

    // [병합 수정] 대시보드 로딩 속도 개선을 위해 '예정된' 수업만 조회하도록 변경
    @Transactional(readOnly = true)
    public List<LessonDTO> getUpcomingSchedulesForTutor(String tutorId) {
        List<ScheduleEntity> approvedSchedules = scheduleRepository.findByTutorIdAndStateSorted(tutorId, "approved");
        List<ScheduleEntity> pendingSchedules = scheduleRepository.findByTutorIdAndStateSorted(tutorId, "pending");

        return Stream.concat(approvedSchedules.stream(), pendingSchedules.stream())
                .map(this::convertToLessonDTO)
                .collect(Collectors.toList());
    }

    // [병합 수정] 스케줄 관리 모달에서 '모든' 예약 정보를 조회하기 위한 메서드
    @Transactional(readOnly = true)
    public List<LessonDTO> getAllSchedulesForTutor(String tutorId) {
        return scheduleRepository.findByScheduleSlot_Tutor_UserId(tutorId).stream()
                .map(this::convertToLessonDTO)
                .collect(Collectors.toList());
    }

    // [병합 수정] 결제 완료 후 호출될 수업 신청 메소드에 isAvailable 상태 변경 로직 추가
    public void createScheduleAfterPayment(Integer slotId, String studentId, String fromStudentMessage, String paymentIntentId) {
        log.info("결제 완료에 따른 수업 생성을 시작합니다. slotId: {}, studentId: {}", slotId, studentId);

        ScheduleSlotEntity slot = scheduleSlotRepository.findById(slotId)
                .orElseThrow(() -> new RuntimeException("수업 슬롯을 찾을 수 없습니다: " + slotId));

        if (slot.getIsAvailable() == 0) {
            throw new IllegalStateException("이미 예약된 수업 시간입니다.");
        }
        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("학생 정보를 찾을 수 없습니다: " + studentId));

        // [핵심 로직 복원] 슬롯을 '예약 불가(0)' 상태로 변경
        slot.setIsAvailable((byte) 0);
        scheduleSlotRepository.save(slot);

        ScheduleEntity newSchedule = ScheduleEntity.builder()
                .scheduleSlot(slot)
                .student(student)
                .state("pending")
                .fromStudentMessage(fromStudentMessage)
                .paymentIntentId(paymentIntentId)
                .build();
        scheduleRepository.save(newSchedule);

        log.info("수업이 성공적으로 생성되었습니다. slotId: {}", slotId);

        String lessonTimeStr = slot.getLessonTime().format(DateTimeFormatter.ofPattern("M월 d일 HH:mm"));
        AlarmDTO alarm = AlarmDTO.builder()
                .message("'" + student.getName() + "'님께서 " + lessonTimeStr + " 수업을 신청했습니다.")
                .type("INFO")
                .url("/")
                .build();
        alarmService.send(slot.getTutor().getUserId(), alarm);
    }

    /**
     * 수업을 취소하는 서비스 메서드
     * @param slotId 취소할 수업의 슬롯 ID
     * @param userId 요청한 사용자의 ID
     * @param userRole 요청한 사용자의 역할
     */
    @Transactional
    public void cancelSchedule(Integer slotId, String userId, String userRole) throws StripeException {
        ScheduleEntity schedule = scheduleRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 스케줄입니다."));
        ScheduleSlotEntity slot = schedule.getScheduleSlot();

        // 1. 권한 확인 (학생 또는 튜터 본인만 취소 가능)
        boolean isStudent = userRole.equals("student") && schedule.getStudent().getUserId().equals(userId);
        boolean isTutor = userRole.equals("tutor") && slot.getTutor().getUserId().equals(userId);
        if (!isStudent && !isTutor) {
            throw new SecurityException("수업을 취소할 권한이 없습니다.");
        }

        // 2. 취소 정책 확인 (approved 상태, 수업 시작 3시간 전)
        if (!"approved".equals(schedule.getState())) {
            throw new IllegalStateException("승인된 수업만 취소할 수 있습니다.");
        }
        if (LocalDateTime.now().isAfter(slot.getLessonTime().minusHours(3))) {
            throw new IllegalStateException("수업 시작 3시간 전까지만 취소가 가능합니다.");
        }

        // 3. Stripe 환불 처리
        paymentService.refundPayment(schedule.getPaymentIntentId());


        // 4. 스케줄 슬롯을 다시 '예약 가능'으로 변경
        slot.setIsAvailable((byte) 1);
        scheduleSlotRepository.save(slot);

        // 5. 스케줄 삭제
        scheduleRepository.delete(schedule);

        // 6. 상대방에게 알람 전송
        String cancellerName = isStudent ? schedule.getStudent().getName() : slot.getTutor().getName();
        String recipientId = isStudent ? slot.getTutor().getUserId() : schedule.getStudent().getUserId();
        String lessonTimeStr = slot.getLessonTime().format(DateTimeFormatter.ofPattern("M월 d일 HH:mm"));

        AlarmDTO alarm = AlarmDTO.builder()
                .message(String.format("'%s'님이 %s 수업을 취소했습니다.", cancellerName, lessonTimeStr))
                .type("WARNING")
                .url("/")
                .build();
        alarmService.send(recipientId, alarm);
    }

//    /** 결제 모듈 테스틀 위해 주석 처리
//     * 학생의 수업 신청을 처리하는 메소드
//     * @param scheduleDTO 수업 신청 정보 (slotId, studentId, fromStudentMessage)
//     */
//    public void applyForLesson(ScheduleDTO scheduleDTO) {
//        // 1. 신청하려는 시간 슬롯(ScheduleSlot) 정보를 DB에서 조회
//        ScheduleSlotEntity scheduleSlot = scheduleSlotRepository.findById(scheduleDTO.getSlotId())
//                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 시간 슬롯입니다."));
//
//        // 2. 해당 슬롯이 이미 예약되었는지 확인
//        if (scheduleSlot.getIsAvailable() == 0) {
//            throw new IllegalStateException("이미 예약된 수업 시간입니다.");
//        }
//
//        // 3. 신청한 학생(User) 정보를 DB에서 조회
//        UserEntity student = userRepository.findById(scheduleDTO.getStudentId())
//                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 학생 ID입니다."));
//
//        // 4. 새로운 ScheduleEntity 생성 및 정보 설정
//        ScheduleEntity newSchedule = ScheduleEntity.builder()
//                .slotId(scheduleSlot.getSlotId())
//                .student(student)
//                .fromStudentMessage(scheduleDTO.getFromStudentMessage())
//                .state("pending") // 초기 상태는 '승인 대기'
//                .build();
//
//        // 5. 생성된 수업 정보를 DB에 저장
//        scheduleRepository.save(newSchedule);
//
//        // 6. 해당 시간 슬롯을 '예약 불가능(0)' 상태로 변경하여 중복 신청 방지
//        scheduleSlot.setIsAvailable((byte)0);
//        scheduleSlotRepository.save(scheduleSlot);
//
//        // 7. 튜터에게 실시간 알림 전송
//        String lessonTimeStr = scheduleSlot.getLessonTime().format(DateTimeFormatter.ofPattern("M월 d일 HH:mm"));
//        AlarmDTO alarm = AlarmDTO.builder()
//                .message("'" + student.getName() + "'님께서 " + lessonTimeStr + " 수업을 신청했습니다.")
//                .type("INFO")
//                .url("/schedule") // 튜터가 자신의 스케줄 페이지로 이동할 수 있는 URL
//                .build();
//        alarmService.send(scheduleSlot.getTutor().getUserId(), alarm);
//    }

    // [병합 수정] 튜터의 수업 요청 처리(승인/거절) 메서드에 isAvailable 상태 변경 로직 추가
    @Transactional
    public void processScheduleRequest(Integer slotId, String newState, String fromTutorMessage, String currentTutorId) {
        ScheduleEntity schedule = scheduleRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 스케줄입니다."));
        ScheduleSlotEntity scheduleSlot = schedule.getScheduleSlot();

        if (!scheduleSlot.getTutor().getUserId().equals(currentTutorId)) {
            throw new SecurityException("해당 스케줄을 처리할 권한이 없습니다.");
        }

        schedule.setState(newState);
        schedule.setFromTutorMessage(fromTutorMessage);
        scheduleRepository.save(schedule);

        // [핵심 로직 복원] 거절된 경우, 시간 슬롯을 다시 '예약 가능(1)'으로 변경
        if ("rejected".equals(newState)) {
            scheduleSlot.setIsAvailable((byte)1);
            scheduleSlotRepository.save(scheduleSlot);
        }

        UserEntity student = schedule.getStudent();
        String lessonTimeStr = scheduleSlot.getLessonTime().format(DateTimeFormatter.ofPattern("M월 d일 HH:mm"));
        String alarmMessage;
        String alarmType;

        if ("approved".equals(newState)) {
            alarmMessage = "'" + scheduleSlot.getTutor().getName() + "' 튜터가 " + lessonTimeStr + " 수업 신청을 승인했습니다.";
            alarmType = "SUCCESS";
        } else {
            alarmMessage = "'" + scheduleSlot.getTutor().getName() + "' 튜터가 " + lessonTimeStr + " 수업 신청을 거절했습니다.";
            alarmType = "WARNING";
        }

        AlarmDTO alarm = AlarmDTO.builder()
                .message(alarmMessage)
                .type(alarmType)
                .url("/")
                .build();
        alarmService.send(student.getUserId(), alarm);
    }

    // 병합용
//    // 튜터 스케줄 조회 서비스 (대시보드 등에서 사용)
//    public List<LessonDTO> getSchedulesForTutor(String tutorId) {
//        List<ScheduleEntity> approvedSchedules = scheduleRepository.findByScheduleSlot_Tutor_UserIdAndState(tutorId, "approved");
//        List<ScheduleEntity> pendingSchedules = scheduleRepository.findByScheduleSlot_Tutor_UserIdAndState(tutorId, "pending");
//        List<ScheduleEntity> completedSchedules = scheduleRepository.findByScheduleSlot_Tutor_UserIdAndState(tutorId, "completed");
//        List<ScheduleEntity> rejectedSchedules = scheduleRepository.findByScheduleSlot_Tutor_UserIdAndState(tutorId, "rejected");
//
//        List<ScheduleEntity> allSchedules = Stream.of(approvedSchedules, pendingSchedules, completedSchedules, rejectedSchedules)
//                .flatMap(List::stream)
//                .collect(Collectors.toList());
//
//        return allSchedules.stream()
//                .map(this::convertToLessonDTO)
//                .collect(Collectors.toList());
//    }
//
//    // 학생 스케줄 조회 서비스 (대시보드 등에서 사용)
//    public List<LessonDTO> getSchedulesForStudent(String studentId) {
//        List<ScheduleEntity> approvedSchedules = scheduleRepository.findSchedulesForStudent(studentId, "approved");
//        List<ScheduleEntity> pendingSchedules = scheduleRepository.findSchedulesForStudent(studentId, "pending");
//        List<ScheduleEntity> completedSchedules = scheduleRepository.findSchedulesForStudent(studentId, "completed");
//        List<ScheduleEntity> rejectedSchedules = scheduleRepository.findSchedulesForStudent(studentId, "rejected");
//
//        List<ScheduleEntity> allSchedules = Stream.of(approvedSchedules, pendingSchedules, completedSchedules, rejectedSchedules)
//                .flatMap(List::stream)
//                .collect(Collectors.toList());
//
//        return allSchedules.stream()
//                .map(this::convertToLessonDTO)
//                .collect(Collectors.toList());
//    }



    public TutorScheduleDTO getSchedulesForTutorProfile(String tutorId, String studentId) {
        List<ScheduleSlotEntity> availableSlots = scheduleSlotRepository.findAvailableSlotsByTutorId(tutorId);
        Map<String, Integer> availableSlotIdsMap = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH");
        availableSlots.forEach(slot -> {
            String timeKey = slot.getLessonTime().format(formatter);
            availableSlotIdsMap.put(timeKey, slot.getSlotId());
        });
        List<LocalDateTime> bookedSlots = scheduleRepository.findBookedTimesByTutorId(tutorId);
        List<LocalDateTime> myConfirmedLessons = new ArrayList<>();
        List<LocalDateTime> myPendingLessons = new ArrayList<>();
        List<LocalDateTime> myConflictedLessons = new ArrayList<>();

        if (studentId != null) {
            myConfirmedLessons = scheduleRepository.findByStudent_UserIdAndScheduleSlot_Tutor_UserIdAndState(studentId, tutorId, "approved").stream()
                    .map(schedule -> schedule.getScheduleSlot().getLessonTime())
                    .collect(Collectors.toList());
            myPendingLessons = scheduleRepository.findByStudent_UserIdAndScheduleSlot_Tutor_UserIdAndState(studentId, tutorId, "pending").stream()
                    .map(schedule -> schedule.getScheduleSlot().getLessonTime())
                    .collect(Collectors.toList());
            myConflictedLessons = scheduleRepository.findMyLessonTimesByStudentId(studentId);
        }
        return TutorScheduleDTO.builder()
                .availableSlotIds(availableSlotIdsMap)
                .bookedSlots(bookedSlots)
                .myConfirmedLessons(myConfirmedLessons)
                .myPendingLessons(myPendingLessons)
                .myConflictedLessons(myConflictedLessons)
                .build();
    }

//    @Transactional
//    public void createScheduleRequest(String studentId, LessonRequestDTO requestDto) {
//        UserEntity student = userRepository.findById(studentId)
//                .orElseThrow(() -> new IllegalArgumentException("학생을 찾을 수 없습니다. ID: " + studentId));
//
//        List<Integer> slotIds = requestDto.getSlotIds();
//        if (slotIds == null || slotIds.isEmpty()) {
//            throw new IllegalArgumentException("요청된 수업 시간이 없습니다.");
//        }
//
//        UserEntity tutor = scheduleSlotRepository.findById(slotIds.get(0))
//                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 슬롯 ID입니다: " + slotIds.get(0)))
//                .getTutor();
//
//        List<ScheduleEntity> savedSchedules = new ArrayList<>();
//        List<String> lessonTimeTexts = new ArrayList<>();
//
//        for (Integer slotId : slotIds) {
//            if (scheduleRepository.existsById(slotId)) {
//                ScheduleSlotEntity slot = scheduleSlotRepository.findById(slotId).get();
//                throw new IllegalStateException("이미 신청되었거나 예약된 시간입니다: " + slot.getLessonTime());
//            }
//
//            ScheduleSlotEntity slot = scheduleSlotRepository.findById(slotId)
//                    .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 슬롯 ID입니다: " + slotId));
//
//            // 💡 [수정] @MapsId 전략에 맞게 ID를 제공할 scheduleSlot 객체 자체를 설정합니다.
//            ScheduleEntity newSchedule = ScheduleEntity.builder()
//                    .scheduleSlot(slot)
//                    .student(student)
//                    .fromStudentMessage(requestDto.getFromStudentMessage())
//                    .state("pending")
//                    .build();
//            savedSchedules.add(scheduleRepository.save(newSchedule));
//
//            lessonTimeTexts.add(slot.getLessonTime().format(DateTimeFormatter.ofPattern("M월 d일(E) HH:mm")));
//        }
//            // 알람 추가 대기
//        if (savedSchedules.isEmpty()) return;
//        try {
//            // 1. 알림에 필요한 데이터를 Map 형태로 구조화 (payload)
//            Map<String, Object> payloadMap = new HashMap<>();
//            payloadMap.put("lessonTime", String.join(", ", lessonTimeTexts));
//            payloadMap.put("fromStudentMessage", requestDto.getFromStudentMessage());
//
//            // 2. 새로운 구조에 맞춰 AlarmDTO를 생성
//            AlarmDTO alarmToSend = AlarmDTO.builder()
//                    // 행위자 정보
//                    .senderId(student.getUserId())
//                    .senderName(student.getName())
//
//                    // 관련 데이터 정보
//                    .relatedEntityId(savedSchedules.get(0).getSlotId()) // Long.valueOf() 제거
//
//                    // 메시지 정보
//                    .type("INFO")
//                    .message(student.getName() + "님이 수업을 신청했습니다.")
//                    .payload(payloadMap)
//
//                    // 기타 정보
//                    .url("/tutor/dashboard")
//                    .build();
//
//            // 3. AlarmService로 전송
//            alarmService.send(tutor.getUserId(), alarmToSend);
//
//        } catch (Exception e) {
//            log.error("수업 요청 알림 생성 또는 전송에 실패했습니다.", e);
//            throw new RuntimeException("알림 처리 중 오류 발생", e);
//        }
//
//    }

    private LessonDTO convertToLessonDTO(ScheduleEntity schedule) {
        if (schedule == null || schedule.getScheduleSlot() == null) {
            return null; // 또는 예외 처리
        }
        return LessonDTO.builder()
                .id(schedule.getSlotId())
                .lessonTime(schedule.getScheduleSlot().getLessonTime().toString())
                .status(schedule.getState())
                .student(new LessonStudentDTO(schedule.getStudent().getUserId(), schedule.getStudent().getName()))
                .tutor(new LessonTutorDTO(schedule.getScheduleSlot().getTutor().getUserId(), schedule.getScheduleSlot().getTutor().getName()))
                .message(schedule.getFromStudentMessage())
                .memoStudent(schedule.getMemoStudent()) // [추가] 학생 메모
                .memoTutor(schedule.getMemoTutor())   // [추가] 튜터 메모
                .build();
    }

    /**
     * [추가] 특정 사용자의 특정 월 스케줄 데이터를 조회하는 메소드
     * @param year 조회할 연도
     * @param month 조회할 월
     * @param userId 사용자 ID
     * @param userRole 사용자 역할 ("student" 또는 "tutor")
     * @return 해당 월의 LessonDTO 리스트
     */
    @Transactional(readOnly = true)
    public List<LessonDTO> getSchedulesForMonth(int year, int month, String userId, String userRole) {
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDateTime startOfMonth = yearMonth.atDay(1).atStartOfDay();
        LocalDateTime endOfMonth = yearMonth.atEndOfMonth().atTime(23, 59, 59);

        List<ScheduleEntity> schedules;
        if ("student".equals(userRole)) {
            schedules = scheduleRepository.findByStudent_UserIdAndScheduleSlot_LessonTimeBetween(userId, startOfMonth, endOfMonth);
        } else if ("tutor".equals(userRole)) {
            schedules = scheduleRepository.findByScheduleSlot_Tutor_UserIdAndScheduleSlot_LessonTimeBetween(userId, startOfMonth, endOfMonth);
        } else {
            return Collections.emptyList();
        }

        return schedules.stream()
                .map(this::convertToLessonDTO)
                .collect(Collectors.toList());
    }


    // [수정] 학생 대시보드 로딩 시 '현재 달'의 스케줄만 조회하도록 변경
    @Transactional(readOnly = true)
    public List<LessonDTO> getSchedulesForStudentDashboard(String studentId) {
        LocalDateTime now = LocalDateTime.now();
        return getSchedulesForMonth(now.getYear(), now.getMonthValue(), studentId, "student");
    }

    // [수정] 튜터 대시보드 로딩 시 '현재 달'의 스케줄만 조회하도록 변경
    @Transactional(readOnly = true)
    public List<LessonDTO> getAllSchedulesForTutorDashboard(String tutorId) {
        LocalDateTime now = LocalDateTime.now();
        return getSchedulesForMonth(now.getYear(), now.getMonthValue(), tutorId, "tutor");
    }

    /**
     * 학생이 자신의 수업에 대한 메모를 업데이트합니다.
     * @param slotId 메모를 업데이트할 스케줄의 ID
     * @param memo 저장할 메모 내용
     * @param studentId 현재 로그인한 학생의 ID
     */
    @Transactional
    public void updateStudentMemo(Integer slotId, String memo, String studentId) {
        ScheduleEntity schedule = scheduleRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 스케줄입니다. ID: " + slotId));

        // 요청한 사용자가 해당 수업의 학생이 맞는지 확인
        if (!schedule.getStudent().getUserId().equals(studentId)) {
            throw new SecurityException("메모를 수정할 권한이 없습니다.");
        }

        schedule.setMemoStudent(memo);
        scheduleRepository.save(schedule);
    }

    /**
     * 튜터가 자신의 수업에 대한 메모를 업데이트합니다.
     * @param slotId 메모를 업데이트할 스케줄의 ID
     * @param memo 저장할 메모 내용
     * @param tutorId 현재 로그인한 튜터의 ID
     */
    @Transactional
    public void updateTutorMemo(Integer slotId, String memo, String tutorId) {
        ScheduleEntity schedule = scheduleRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 스케줄입니다. ID: " + slotId));

        // 요청한 사용자가 해당 수업의 튜터가 맞는지 확인
        if (!schedule.getScheduleSlot().getTutor().getUserId().equals(tutorId)) {
            throw new SecurityException("메모를 수정할 권한이 없습니다.");
        }

        schedule.setMemoTutor(memo);
        scheduleRepository.save(schedule);
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    private static class LessonRequestNotification {
        private Integer requestId; // 이 ID는 이제 slotId가 됩니다.
        private String studentName;
        private String lessonTime;
        private String message;
    }

    /**
     * 수업 끝난 후 상태 변경 메서드
     * @param slotId
     */
    @Transactional
    public void changeScheduleState(Integer slotId, String newState) {
        // 1. 스케줄 정보 조회
        ScheduleEntity schedule = scheduleRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 스케줄입니다."));

        // 2. 상태 업데이트
        schedule.setState(newState);
        scheduleRepository.save(schedule);
    }
}