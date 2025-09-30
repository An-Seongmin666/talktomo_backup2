package net.datasa.b1102.talktomo.service;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.StudentProfileModalDTO;
import net.datasa.b1102.talktomo.domain.entity.BlackListID;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.BlackListRepository;
import net.datasa.b1102.talktomo.repository.ReviewRepository;
import net.datasa.b1102.talktomo.repository.ScheduleRepository;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ScheduleRepository scheduleRepository;
    private final BlackListRepository blackListRepository;

    public Map<String, Object> getStudentProfileData(String studentId) {
        // 1. 학생 기본 정보 조회
        UserEntity studentUser = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("학생을 찾을 수 없습니다: " + studentId));

        // 2. 학생 평균 평점 계산
        Double averageRating = reviewRepository.calculateAverageStudentRating(studentId).orElse(0.0);

        // 3. 데이터를 Map에 담아 반환
        Map<String, Object> profileData = new HashMap<>();
        profileData.put("studentUser", studentUser);
        profileData.put("averageRating", averageRating);

        return profileData;
    }

    /**
     * [추가] 튜터용 학생 정보 모달에 필요한 데이터를 조회하는 서비스
     */
    public StudentProfileModalDTO getStudentProfileForModal(String studentId, String tutorId) {
        UserEntity studentUser = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("학생을 찾을 수 없습니다: " + studentId));

        Double averageRating = reviewRepository.calculateAverageStudentRating(studentId).orElse(0.0);
        boolean isBlacklisted = blackListRepository.existsById(new BlackListID(tutorId, studentId));

        List<ScheduleEntity> recentSchedules = scheduleRepository.findRecentCompletedLessons(tutorId, studentId, PageRequest.of(0, 5));
        List<StudentProfileModalDTO.CompletedLesson> recentLessons = recentSchedules.stream()
                .map(schedule -> StudentProfileModalDTO.CompletedLesson.builder()
                        .lessonTime(schedule.getScheduleSlot().getLessonTime())
                        .build())
                .collect(Collectors.toList());

        long totalCompletedLessons = scheduleRepository.countByScheduleSlot_Tutor_UserIdAndStudent_UserIdAndState(tutorId, studentId, "completed");

        return StudentProfileModalDTO.builder()
                .studentId(studentUser.getUserId())
                .studentName(studentUser.getName())
                .averageRating(averageRating)
                .isBlacklisted(isBlacklisted)
                .totalCompletedLessons(totalCompletedLessons)
                .recentLessons(recentLessons)
                .build();
    }
}
