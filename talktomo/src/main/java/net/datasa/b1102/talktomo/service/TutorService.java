package net.datasa.b1102.talktomo.service;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.*;
import net.datasa.b1102.talktomo.domain.entity.ReviewEntity;
import net.datasa.b1102.talktomo.domain.entity.ScheduleSlotEntity;
import net.datasa.b1102.talktomo.domain.entity.TutorEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TutorService {

    private final UserRepository userRepository;
    private final TutorRepository tutorRepository;
    private final ReviewRepository reviewRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final ScheduleRepository scheduleRepository;
    private final ListService listService;

    public Map<String, Object> getTutorProfileData(String tutorId, String studentId) {
        // 1. 튜터의 기본 User 정보 조회 (이름, 역할 등)
        UserEntity tutorUser = userRepository.findById(tutorId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다: " + tutorId));
        // 2. 튜터의 상세 정보 조회 (소개글, 수업료 등)
        TutorEntity tutorEntity = tutorRepository.findById(tutorId)
                .orElseThrow(() -> new IllegalArgumentException("튜터 정보를 찾을 수 없습니다: " + tutorId));
        // 3. 튜터에게 달린 '학생 리뷰'만 조회하도록 변경
        List<ReviewEntity> studentReviews = reviewRepository.findStudentReviewsForTutor(tutorId);
        // 4. 평균 평점 계산
        Double averageRating = reviewRepository.calculateAverageTutorRating(tutorId).orElse(0.0);

        // ▼▼▼▼▼ [이 부분을 수정합니다] ▼▼▼▼▼
        // 5. 리뷰 개수를 별도의 쿼리로 정확하게 계산합니다.
        long reviewCount = reviewRepository.countByTutorWithRating(tutorId);
        // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲

        // 5. [추가] 튜터의 모든 수업 가능 시간(ScheduleSlot) 조회
        List<ScheduleSlotEntity> slots = scheduleSlotRepository.findAllByTutor_UserId(tutorId);

        // 6. 조회된 데이터를 DTO로 변환
        TutorDTO tutorDTO = toTutorDTO(tutorEntity);
        List<ReviewDTO> reviewDTOs = studentReviews.stream().map(this::toReviewDTO).collect(Collectors.toList());
        List<ScheduleSlotDTO> slotDTOs = slots.stream().map(ScheduleSlotDTO::toDTO).collect(Collectors.toList());

        // 7. 모든 데이터를 Map에 담아 반환
        Map<String, Object> profileData = new HashMap<>();
        profileData.put("tutorUser", tutorUser);
        profileData.put("tutorDetails", tutorDTO);
        profileData.put("reviews", reviewDTOs);
        profileData.put("averageRating", averageRating);
        // ▼▼▼▼▼ [이 부분도 수정합니다] ▼▼▼▼▼
        // 기존의 reviewDTOs.size() 대신 새로 계산한 reviewCount를 사용합니다.
        profileData.put("reviewCount", reviewCount);
        // ▲▲▲▲▲ [수정 완료] ▲▲▲▲▲
        profileData.put("scheduleSlots", slotDTOs); // [추가] 뷰로 전달할 데이터에 스케줄 DTO 리스트 추가

        // 학생이 로그인한 경우, 해당 학생의 관심 튜터 목록 조회
        if (studentId != null) {
            Set<String> favoriteTutorIds = listService.getFavoriteTutors(studentId)
                    .stream()
                    .map(FavoriteListDTO::getFavoriteTutorId)
                    .collect(Collectors.toSet());
            profileData.put("favoriteTutorIds", favoriteTutorIds);
        }

        return profileData;
    }

    /**
     * ✅ [추가] 특정 튜터의 학생층 통계(성별, 연령대)를 계산하는 메소드
     * @param tutorId 통계를 조회할 튜터의 ID
     * @return 학생층 통계 DTO
     */
    public StudentDemographicsDTO getStudentDemographics(String tutorId) {
        // 1. 해당 튜터와 수업을 완료한 학생 목록을 조회합니다.
        List<UserEntity> students = scheduleRepository.findDistinctStudentsByTutorId(tutorId);

        // 2. 성별 비율을 집계합니다.
        Map<String, Long> genderRatio = students.stream()
                .collect(Collectors.groupingBy(UserEntity::getGender, Collectors.counting()));

        // 3. 연령대별 비율을 집계합니다.
        Map<String, Long> ageGroupRatio = new LinkedHashMap<>();
        ageGroupRatio.put("10대", 0L);
        ageGroupRatio.put("20대", 0L);
        ageGroupRatio.put("30대", 0L);
        ageGroupRatio.put("40대", 0L);
        ageGroupRatio.put("50대 이상", 0L);

        LocalDate today = LocalDate.now();
        for (UserEntity student : students) {
            // User ID (생년월일)로부터 나이 계산
            try {
                LocalDate birthDate = LocalDate.parse(student.getUserId().substring(0, 8), DateTimeFormatter.ofPattern("yyyyMMdd"));
                int age = Period.between(birthDate, today).getYears();

                if (age < 20) {
                    ageGroupRatio.merge("10대", 1L, Long::sum);
                } else if (age < 30) {
                    ageGroupRatio.merge("20대", 1L, Long::sum);
                } else if (age < 40) {
                    ageGroupRatio.merge("30대", 1L, Long::sum);
                } else if (age < 50) {
                    ageGroupRatio.merge("40대", 1L, Long::sum);
                } else {
                    ageGroupRatio.merge("50대 이상", 1L, Long::sum);
                }
            } catch (Exception e) {
                // 생년월일 파싱에 실패하는 경우 (ID 형식이 다르거나 잘못된 데이터)는 무시
            }
        }

        // 4. 최종 DTO로 빌드하여 반환합니다.
        return StudentDemographicsDTO.builder()
                .genderRatio(genderRatio)
                .ageGroupRatio(ageGroupRatio)
                .build();
    }

    private TutorDTO toTutorDTO(TutorEntity entity) {
        return TutorDTO.builder()
                .tutorId(entity.getTutorId())
                .language(entity.getLanguage())
                .languageAvailable(entity.isLanguageAvailable())
                .introduction(entity.getIntroduction())
                .budget(entity.getBudget())
                .profileThumbFileName(entity.getProfileThumbFileName())
                .build();
    }

    private ReviewDTO toReviewDTO(ReviewEntity entity) {
        return ReviewDTO.builder()
                .slotId(entity.getSlotId())
                .studentId(entity.getStudent().getUserId())
                .studentName(entity.getStudent().getName())
                .tutorId(entity.getTutor().getUserId())
                .tutorRating(entity.getTutorRating())
                .studentRating(entity.getStudentRating())
                .comment(entity.getComment())
                .feedback(entity.getFeedback())
                .lessonTime(entity.getScheduleEntity().getScheduleSlot().getLessonTime())
                .build();
    }
}