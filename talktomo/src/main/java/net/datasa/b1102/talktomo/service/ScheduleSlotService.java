package net.datasa.b1102.talktomo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.dto.ScheduleSlotDTO;
import net.datasa.b1102.talktomo.domain.dto.ScheduleSlotUpdateRequestDTO;
import net.datasa.b1102.talktomo.domain.dto.UserDTO;
import net.datasa.b1102.talktomo.domain.entity.ScheduleSlotEntity;
import net.datasa.b1102.talktomo.domain.entity.TutorEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.ScheduleRepository;
import net.datasa.b1102.talktomo.repository.ScheduleSlotRepository;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduleSlotService {

    private final ScheduleRepository scheduleRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final UserRepository userRepository;

    /**
     * 만료된 스케줄 슬롯을 정리하는 스케줄러 메서드
     */
    @Transactional
    @Scheduled(cron = "0 10 19 * * *", zone = "Asia/Seoul") // 매일 0초 10분 19시에 실행
    public void cleanupExpiredSlots() {
        log.info("만료된 스케줄 슬롯 정리 작업 시작...");
        int deletedCount = scheduleSlotRepository.deleteExpiredAndAvailableSlots(LocalDateTime.now());
        log.info("총 {}개의 만료된 스케줄 슬롯을 정리했습니다.", deletedCount);
    }

//    /**
//     * ✅ [신규 추가] 특정 튜터의 모든 수업 가능 시간 정보를 조회하여 DTO 리스트로 반환합니다.
//     */
//    public List<ScheduleSlotDTO> getAllTutorSlots(String tutorId) {
//        List<ScheduleSlotEntity> slots = scheduleSlotRepository.findAllByTutor_UserId(tutorId);
//        return slots.stream()
//                .map(ScheduleSlotDTO::toDTO)
//                .collect(Collectors.toList());
//    }

//    /**
//     * 특정 튜터의 특정 날짜에 등록된 수업 가능 시간 목록을 조회합니다.
//     * @param tutorId 튜터 ID
//     * @param date 조회할 날짜
//     * @return 해당 날짜에 등록된 시간(hour) 목록
//     */
//    public List<Integer> getTutorSlotsForDate(String tutorId, LocalDate date) {
//        LocalDateTime startOfDay = LocalDateTime.of(date, LocalTime.MIN);
//        LocalDateTime endOfDay = LocalDateTime.of(date, LocalTime.MAX);
//
//        List<ScheduleSlotEntity> slots = scheduleSlotRepository.findByTutor_UserIdAndLessonTimeBetween(tutorId, startOfDay, endOfDay);
//
//        return slots.stream()
//                .map(slot -> slot.getLessonTime().getHour())
//                .collect(Collectors.toList());
//    }

//    /**
//     * 튜터의 특정 날짜 수업 가능 시간을 업데이트합니다. (기존 데이터 삭제 후 새로 생성)
//     * @param tutorId 튜터 ID
//     * @param requestDTO 날짜와 시간 정보가 담긴 DTO
//     */
//    @Transactional
//    public void updateTutorSlots(String tutorId, ScheduleSlotUpdateRequestDTO requestDTO) {
//        // 1. 요청받은 날짜 문자열을 LocalDate 객체로 변환
//        LocalDate date = LocalDate.parse(requestDTO.getDate(), DateTimeFormatter.ISO_LOCAL_DATE);
//        LocalDateTime startOfDay = LocalDateTime.of(date, LocalTime.MIN);
//        LocalDateTime endOfDay = LocalDateTime.of(date, LocalTime.MAX);
//
//        // 2. 해당 튜터의 해당 날짜 스케줄을 모두 삭제
//        scheduleSlotRepository.deleteByTutor_UserIdAndLessonTimeBetween(tutorId, startOfDay, endOfDay);
//
//        // 3. 요청받은 시간이 있을 경우에만 새로 생성
//        UserEntity tutor = userRepository.findById(tutorId)
//                .orElseThrow(() -> new IllegalArgumentException("해당 튜터를 찾을 수 없습니다: " + tutorId));
//
//        List<ScheduleSlotEntity> newSlots = requestDTO.getHours().stream()
//                .map(hour -> {
//                    LocalDateTime lessonTime = LocalDateTime.of(date, LocalTime.of(hour, 0));
//                    return ScheduleSlotEntity.builder()
//                            .tutor(tutor)
//                            .lessonTime(lessonTime)
//                            .isAvailable((byte)1) // 1: 예약 가능
//                            .build();
//                })
//                .collect(Collectors.toList());
//
//        // 4. 새로운 스케줄 목록을 DB에 저장
//        scheduleSlotRepository.saveAll(newSlots);
//    }

    //병합용
//    /**
//     * 특정 기간의 스케줄 슬롯을 조회하고, 존재하지 않는 슬롯은 '수업 불가' 상태로 자동 생성하는 메서드
//     */
//    @Transactional
//    public List<ScheduleSlotDTO> getAndCreateSlotsByTutorForDateRange(String tutorId, LocalDate startDate, LocalDate endDate) {
//        UserEntity tutor = userRepository.findById(tutorId)
//                .orElseThrow(() -> new IllegalArgumentException("튜터를 찾을 수 없습니다. ID: " + tutorId));
//
//        // 1. DB에서 해당 기간에 이미 존재하는 슬롯들을 가져옵니다.
//        List<ScheduleSlotEntity> existingSlots = scheduleSlotRepository.findByTutor_UserIdAndLessonTimeBetween(
//                tutorId,
//                startDate.atStartOfDay(),
//                endDate.plusDays(1).atStartOfDay()
//        );
//        Set<LocalDateTime> existingTimes = existingSlots.stream()
//                .map(ScheduleSlotEntity::getLessonTime)
//                .collect(Collectors.toSet());
//
//        // 2. 존재하지 않는 시간의 슬롯들을 '수업 불가(isAvailable=false)' 상태로 새로 만듭니다.
//        List<ScheduleSlotEntity> newSlotsToCreate = new ArrayList<>();
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            for (int hour = 9; hour <= 22; hour++) {
//                LocalDateTime lessonTime = LocalDateTime.of(date, java.time.LocalTime.of(hour, 0));                if (!existingTimes.contains(lessonTime)) {
//                    ScheduleSlotEntity newSlot = ScheduleSlotEntity.builder()
//                            .tutor(tutor)
//                            .lessonTime(lessonTime)
//                            .isAvailable((byte)0)
//                            .build();
//                    newSlotsToCreate.add(newSlot);
//                }
//            }
//        }
//
//        // 3. 새로 만들 슬롯이 있다면 DB에 한 번에 저장합니다.
//        if (!newSlotsToCreate.isEmpty()) {
//            scheduleSlotRepository.saveAll(newSlotsToCreate);
//            existingSlots.addAll(newSlotsToCreate);
//        }
//
//        // 4. 기존 슬롯과 새로 만든 슬롯을 모두 합쳐서 시간순으로 정렬한 후 반환합니다.
//        return existingSlots.stream()
//                .sorted(Comparator.comparing(ScheduleSlotEntity::getLessonTime))
//                .map(this::convertToScheduleSlotDTO)
//                .collect(Collectors.toList());
//    }
//    // --- [수정 종료] ---


//    @Transactional
//    public void updateAvailability(ScheduleSlotDTO slotDto, String tutorId) {
//        ScheduleSlotEntity slot = scheduleSlotRepository.findById(slotDto.getSlotId())
//                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 스케줄 슬롯입니다. ID: " + slotDto.getSlotId()));
//
//        if (!slot.getTutor().getUserId().equals(tutorId)) {
//            throw new SecurityException("자신의 스케줄만 수정할 수 있습니다.");
//        }
//        slot.setIsAvailable(slotDto.getIsAvailable());
//    }

    /**
     * [병합 수정] 특정 기간의 스케줄 슬롯을 '조회'만 하도록 변경. (자동 생성 로직 제거)
     * mainTutor.html의 관리 모달에서 사용됩니다.
     */
    public List<ScheduleSlotDTO> getSlotsByTutorForDateRange(String tutorId, LocalDate startDate, LocalDate endDate) {
        List<ScheduleSlotEntity> existingSlots = scheduleSlotRepository.findByTutor_UserIdAndLessonTimeBetween(
                tutorId,
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        );

        return existingSlots.stream()
                .sorted(Comparator.comparing(ScheduleSlotEntity::getLessonTime))
                .map(this::convertToScheduleSlotDTO)
                .collect(Collectors.toList());
    }

    /**
     * [병합 수정] 튜터가 설정한 한 주의 스케줄을 DB에 반영합니다. (생성 및 삭제)
     * @param weeklySchedule 프론트에서 받은 주간 스케줄 맵. Key: "YYYY-MM-DD", Value: [시간 목록]
     * @param tutorId 현재 요청한 튜터의 ID
     */
    @Transactional
    public void updateWeeklySlots(String tutorId, Map<String, List<Integer>> weeklySchedule) {
        if (weeklySchedule.isEmpty()) {
            return;
        }
        // 1. 업데이트 대상 기간 계산
        LocalDate startDate = LocalDate.parse(weeklySchedule.keySet().stream().min(String::compareTo).get());
        LocalDate endDate = LocalDate.parse(weeklySchedule.keySet().stream().max(String::compareTo).get());

        // 2. 해당 기간의 '예약되지 않은' 기존 슬롯들을 DB에서 조회
        List<ScheduleSlotEntity> existingUnbookedSlots = scheduleSlotRepository.findUnbookedSlotsByTutorAndDateRange(
                tutorId, startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay()
        );

        UserEntity tutor = userRepository.findById(tutorId)
                .orElseThrow(() -> new IllegalArgumentException("튜터를 찾을 수 없습니다. ID: " + tutorId));

        List<ScheduleSlotEntity> slotsToSave = new ArrayList<>();
        List<ScheduleSlotEntity> slotsToDelete = new ArrayList<>(existingUnbookedSlots);

        // 3. 프론트에서 받은 weeklySchedule을 순회하며 DB와 비교
        weeklySchedule.forEach((dateStr, hours) -> {
            LocalDate date = LocalDate.parse(dateStr);
            hours.forEach(hour -> {
                LocalDateTime lessonTime = date.atTime(hour, 0);

                // 기존에 존재하던 슬롯인지 확인
                ScheduleSlotEntity existingSlot = existingUnbookedSlots.stream()
                        .filter(s -> s.getLessonTime().equals(lessonTime))
                        .findFirst()
                        .orElse(null);

                if (existingSlot != null) {
                    // 프론트에서 보낸 시간에 해당하는 슬롯이 DB에도 있으면, 삭제 대상에서 제외
                    slotsToDelete.remove(existingSlot);
                } else {
                    // 프론트에서 보낸 시간에 해당하는 슬롯이 DB에 없으면, 새로 생성할 목록에 추가
                    slotsToSave.add(ScheduleSlotEntity.builder()
                            .tutor(tutor)
                            .lessonTime(lessonTime)
                            .isAvailable((byte)1)
                            .build());
                }
            });
        });

        // 4. DB 작업 수행
        if (!slotsToDelete.isEmpty()) {
            scheduleSlotRepository.deleteAll(slotsToDelete);
        }
        if (!slotsToSave.isEmpty()) {
            scheduleSlotRepository.saveAll(slotsToSave);
        }
    }


    private ScheduleSlotDTO convertToScheduleSlotDTO(ScheduleSlotEntity entity) {
        return ScheduleSlotDTO.builder()
                .slotId(entity.getSlotId())
                .tutorId(entity.getTutor().getUserId())
                .lessonTime(entity.getLessonTime())
                .isAvailable(entity.getIsAvailable())
                .build();
    }
}

