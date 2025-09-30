package net.datasa.b1102.talktomo.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.dto.*;
import net.datasa.b1102.talktomo.domain.entity.ScheduleEntity;
import net.datasa.b1102.talktomo.domain.entity.StudentEntity;
import net.datasa.b1102.talktomo.domain.entity.TutorEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.*;
import org.apache.catalina.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 회원 가입, 관리, 탈퇴 관련 Service
 */
@RequiredArgsConstructor
@Service
@Transactional
@Slf4j
public class MemberService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TutorRepository tutorRepository;
    private final FavoriteListRepository favoriteListRepository;
    private final BlackListRepository blackListRepository;
    private final InfoRepository infoRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final ScheduleRepository scheduleRepository;
    private final ReviewRepository reviewRepository;
    private final FileManager fileManager;
    // 패스워드 암호화
    private final BCryptPasswordEncoder passwordEncoder;
    private final AlarmService alarmService;
    private final ObjectMapper objectMapper;

    /**
     * ✅ [추가] ID 존재 여부를 확인하는 서비스 메소드
     * @param userId 확인할 사용자 ID
     * @return DB에 ID가 존재하면 true, 아니면 false
     */
    @Transactional(readOnly = true) // 데이터 변경이 없는 조회 작업이므로 readOnly=true로 성능 최적화
    public boolean isIdExists(String userId) {
        return userRepository.existsById(userId);
    }

    /**
     * 통합 회원가입 처리를 위한 새로운 메서드.
     * User 정보와 Student 또는 Tutor 정보를 하나의 트랜잭션으로 저장합니다.
     */
    @Transactional
    public void join(JoinDTO dto, MultipartFile profileImage, MultipartFile certificationFile) throws IOException {
        // 1. UserEntity 생성 및 저장
        UserEntity userEntity = UserEntity.builder()
                .userId(dto.getUserId())
                .password(passwordEncoder.encode(dto.getPassword()))
                .userRole(dto.getUserRole())
                .state("active")
                .email(dto.getEmail()) // email 필드는 userId가 아닌 email 필드를 사용하도록 수정
                .name(dto.getName())
                .gender(dto.getGender())
                .build();

        // 2. 역할(Role)에 따라 분기하여 추가 정보 저장
        if ("student".equals(dto.getUserRole())) {
            StudentEntity student = StudentEntity.builder()
                    .user(userEntity)
                    .language(dto.getStudentLanguage())
                    .languageOther(dto.isLanguageOther())
                    .budgetTop(dto.getBudgetTop())
                    .budgetBottom(dto.getBudgetBottom())
                    .build();
            userEntity.setStudent(student);

        } else if ("tutor".equals(dto.getUserRole())) {
            TutorEntity.TutorEntityBuilder tutorBuilder = TutorEntity.builder()
                    .user(userEntity)
                    .language(dto.getTutorLanguage())
                    .languageAvailable(dto.isLanguageAvailable())
                    .introduction(dto.getIntroduction())
                    .budget(dto.getBudget())
                    .approval("apply_request");

            // 프로필 이미지 파일 처리
            if (profileImage != null && !profileImage.isEmpty() && fileManager.isImageFile(profileImage)) {
                String profileUrl = fileManager.uploadFile(profileImage, "profiles/");
                String thumbUrl = fileManager.createAndUploadThumbnail(profileImage, "profiles/");
                tutorBuilder.profileOriginalName(profileImage.getOriginalFilename());
                tutorBuilder.profileFileName(profileUrl);
                tutorBuilder.profileThumbFileName(thumbUrl);
            }

            // 자격증 파일 처리
            if (certificationFile != null && !certificationFile.isEmpty()) {
                String certUrl = fileManager.uploadFile(certificationFile, "certifications/");
                tutorBuilder.certificationOriginalName(certificationFile.getOriginalFilename());
                tutorBuilder.certificationFileName(certUrl);
            }

            TutorEntity tutor = tutorBuilder.build();
            userEntity.setTutor(tutor);
        } else {
            throw new IllegalArgumentException("유효하지 않은 사용자 역할입니다: " + dto.getUserRole());
        }
        userRepository.save(userEntity);
    }

//    /** (회원가입 메서드 일원화로 주석처리 차후 문제 없을 시 삭제 예정)
//     * 유저 정보 등록
//     * @param userDTO 등록할 정보
//     */
//    public void userJoin(UserDTO userDTO) {
//        UserEntity userEntity = UserEntity.builder()
//                .userId(userDTO.getUserId())
//                .password(passwordEncoder.encode(userDTO.getPassword()))
//                //.password(userDTO.getPassword())
//                .userRole(userDTO.getUserRole())
//                .state("active")
//                .email(userDTO.getUserId())
//                .name(userDTO.getName())
//                .gender(userDTO.getGender())
//                .build();
//
//        userRepository.save(userEntity);
//    }
//
//    /**
//     * 학생 정보 등록
//     * @param studentDTO 등록할 정보
//     */
//    public void studentJoin(StudentDTO studentDTO){
//
//        // UserEntity 를 조회
//        UserEntity userEntity = userRepository.findById(studentDTO.getStudentId())
//                .orElseThrow(() -> new IllegalArgumentException("사용자 정보를 찾을 수 없습니다."));
//
//        StudentEntity student = StudentEntity.builder()
//                .user(userEntity) // 관계의 주인에 UserEntity를 설정
//                .language(studentDTO.getLanguage())
//                .languageOther(studentDTO.isLanguageOther())
//                .budgetTop(studentDTO.getBudgetTop())
//                .budgetBottom(studentDTO.getBudgetBottom())
//                .build();
//
//        studentRepository.save(student);
//    }
//
//    /**
//     * 튜터 정보 등록
//     * @param tutorDTO 등록할 정보
//     * @param profileImage 프로필 이미지
//     * @param certificationFile 자격증 파일
//     */
//    /**
//     * ✅ [핵심 수정] 튜터 신규 가입 시 파일 업로드 로직을 추가하고, IOException을 던지도록 선언합니다.
//     * Controller의 try-catch 구문이 정상적으로 동작하도록 합니다.
//     */
//    public void tutorJoin(TutorDTO tutorDTO, MultipartFile profileImage, MultipartFile certificationFile) throws IOException {
//        UserEntity userEntity = userRepository.findById(tutorDTO.getTutorId())
//                .orElseThrow(() -> new IllegalArgumentException("사용자 정보를 찾을 수 없습니다."));
//
//        TutorEntity.TutorEntityBuilder tutorBuilder = TutorEntity.builder()
//                .user(userEntity)
//                .language(tutorDTO.getLanguage())
//                .languageAvailable(tutorDTO.isLanguageAvailable())
//                .introduction(tutorDTO.getIntroduction())
//                .budget(tutorDTO.getBudget())
//                .approval("apply_request");
//
//        // 프로필 이미지가 있고, 이미지 파일이 맞다면 S3의 'profiles/' 최종 경로에 바로 저장합니다.
//        if (profileImage != null && !profileImage.isEmpty() && fileManager.isImageFile(profileImage)) {
//            String profileUrl = fileManager.uploadFile(profileImage, "profiles/");
//            String thumbUrl = fileManager.createAndUploadThumbnail(profileImage, "profiles/");
//            tutorBuilder.profileOriginalName(profileImage.getOriginalFilename());
//            tutorBuilder.profileFileName(profileUrl);
//            tutorBuilder.profileThumbFileName(thumbUrl);
//        }
//
//        // 자격증 파일이 있다면 S3의 'certifications/' 최종 경로에 바로 저장합니다.
//        if (certificationFile != null && !certificationFile.isEmpty()) {
//            String certUrl = fileManager.uploadFile(certificationFile, "certifications/");
//            tutorBuilder.certificationOriginalName(certificationFile.getOriginalFilename());
//            tutorBuilder.certificationFileName(certUrl);
//        }
//
//        tutorRepository.save(tutorBuilder.build());
//    }

    /**
     * ✅ [로직 개선] 마이페이지 조회 로직을 간소화합니다.
     * 이제 pending_changes 컬럼을 사용하므로, 사용자는 항상 DB의 원본 데이터만 보게 됩니다.
     * 복잡한 JSON 파싱 로직이 더 이상 필요 없습니다.
     */
    @Transactional(readOnly = true)
    public UserProfileDTO getUserProfile(String userId) {
        UserEntity userEntity = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("사용자 정보를 찾을 수 없습니다: " + userId));
        UserProfileDTO userProfile = new UserProfileDTO();
        userProfile.setUserId(userEntity.getUserId());
        userProfile.setUserRole(userEntity.getUserRole());
        userProfile.setName(userEntity.getName());
        userProfile.setEmail(userEntity.getEmail());
        userProfile.setGender(userEntity.getGender());

        if ("tutor".equals(userEntity.getUserRole())) {
            TutorEntity tutorEntity = tutorRepository.findById(userId)
                    .orElseThrow(() -> new EntityNotFoundException("튜터 정보를 찾을 수 없습니다: " + userId));

            userProfile.setTutorLanguage(tutorEntity.getLanguage());
            userProfile.setLanguageAvailable(tutorEntity.isLanguageAvailable());
            userProfile.setBudget(tutorEntity.getBudget());
            userProfile.setProfileThumbFileName(tutorEntity.getProfileThumbFileName());
            userProfile.setIntroduction(tutorEntity.getIntroduction());

        } else if ("student".equals(userEntity.getUserRole())) {
            studentRepository.findById(userId).ifPresent(s -> {
                userProfile.setStudentLanguage(s.getLanguage());
                userProfile.setLanguageOther(s.isLanguageOther());
                userProfile.setBudgetTop(s.getBudgetTop());
                userProfile.setBudgetBottom(s.getBudgetBottom());
            });
        }
        return userProfile;
    }

    /**
     * 공통 정보 수정
     * @param userDTO 수정할 정보
     */
    public void updateUser(UserDTO userDTO) {
        UserEntity userEntity = userRepository.findById(userDTO.getUserId())
                .orElseThrow(() -> new EntityNotFoundException(userDTO.getUserId() + " : 아이디가 없습니다."));

        if (!userDTO.getPassword().isEmpty()) {       // 비밀번호 새로 입력시 수정. 입력X 시 비밀번호 외 정보만 수정
            userEntity.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        }
        userEntity.setEmail(userDTO.getEmail());
        userEntity.setName(userDTO.getName());
        userEntity.setGender(userDTO.getGender());

    }

    /**
     * 학생 정보 수정
     * @param studentDTO 수정할 정보
     */
    public void updateStudent(StudentDTO studentDTO) {
        StudentEntity studentEntity = studentRepository.findById(studentDTO.getStudentId())
                .orElseThrow(() -> new IllegalArgumentException("해당 학생 정보를 찾을 수 없습니다."));

        studentEntity.setLanguage(studentDTO.getLanguage());
        studentEntity.setLanguageOther(studentDTO.isLanguageOther());
        studentEntity.setBudgetTop(studentDTO.getBudgetTop());
        studentEntity.setBudgetBottom(studentDTO.getBudgetBottom());
    }

    /**
     * 튜터가 정보 수정을 요청할 때 파일과 텍스트 데이터를 임시 저장하는 메소드.
     */
    @Transactional
    public void requestTutorUpdate(TutorUpdateFormDTO form, MultipartFile profileImage, MultipartFile certificationFile) throws IOException {
        TutorEntity tutorEntity = tutorRepository.findById(form.getTutorId())
                .orElseThrow(() -> new IllegalArgumentException("해당 ID의 튜터를 찾을 수 없습니다: " + form.getTutorId()));

        // ✅ [핵심 수정] 알람 메시지에 사용할 '현재 이름'을 DB에서 직접 조회합니다.
        String currentTutorName = tutorEntity.getUser().getName();

        Map<String, Object> updates = new HashMap<>();
        updates.put("name", form.getName()); // Map에는 새로운 이름을 저장합니다.
        // ... (기타 정보 저장) ...
        updates.put("email", form.getEmail());
        updates.put("introduction", form.getIntroduction());
        updates.put("language", form.getLanguage());
        updates.put("languageAvailable", form.isLanguageAvailable());
        updates.put("budget", form.getBudget());

        if (form.getPassword() != null && !form.getPassword().trim().isEmpty()) {
            updates.put("password", passwordEncoder.encode(form.getPassword()));
        }

        if (profileImage != null && !profileImage.isEmpty() && fileManager.isImageFile(profileImage)) {
            String tempProfileName = profileImage.getOriginalFilename();
            String tempProfileUrl = fileManager.uploadFile(profileImage, "temp/");
            String tempThumbUrl = fileManager.createAndUploadThumbnail(profileImage, "temp/");
            updates.put("profileOriginalName", tempProfileName);
            updates.put("profileFileName", tempProfileUrl);
            updates.put("profileThumbFileName", tempThumbUrl);
        }

        if (certificationFile != null && !certificationFile.isEmpty()) {
            String tempCertName = certificationFile.getOriginalFilename();
            String tempCertUrl = fileManager.uploadFile(certificationFile, "temp/");
            updates.put("certificationOriginalName", tempCertName);
            updates.put("certificationFileName", tempCertUrl);
        }

        try {
            String updatesJson = objectMapper.writeValueAsString(updates);
            tutorEntity.setPendingChanges(updatesJson);
            tutorEntity.setApproval("edit_request");
            tutorRepository.save(tutorEntity);

            List<UserEntity> admins = userRepository.findByUserRole("admin");
            // ✅ [핵심 수정] 알람 메시지를 만들 때, form.getName() 대신 위에서 조회한 '현재 이름'을 사용합니다.
            AlarmDTO alarm = AlarmDTO.builder()
                    .message("'" + currentTutorName + "' 튜터의 정보 수정 요청이 접수되었습니다.")
                    .type("INFO")
                    .url("/admin?view=edit-requests")
                    .build();
            for (UserEntity admin : admins) {
                alarmService.send(admin.getUserId(), alarm);
            }
        } catch (JsonProcessingException e) {
            throw new RuntimeException("튜터 정보 수정 요청 처리 중 오류가 발생했습니다.", e);
        }
    }

//    /** (기존 메서드 백업용)
//     * 튜터 정보 수정
//     * @param tutorDTO 수정할 정보
//     * @param profileImage 새 프로필 이미지
//     * @param certificationFile 새 자격증 파일
//     */
//    public void updateTutor(TutorDTO tutorDTO, MultipartFile profileImage, MultipartFile certificationFile) {
//        TutorEntity tutorEntity = tutorRepository.findById(tutorDTO.getTutorId())
//                .orElseThrow(() -> new IllegalArgumentException("해당 튜터 정보를 찾을 수 없습니다."));
//
//        tutorEntity.setLanguage(tutorDTO.getLanguage());
//        tutorEntity.setLanguageAvailable(tutorDTO.isLanguageAvailable());
//        tutorEntity.setIntroduction(tutorDTO.getIntroduction());
//        tutorEntity.setBudget(tutorDTO.getBudget());
//        tutorEntity.setApproval("edit_request");
//
//        try {
//            if (profileImage != null && !profileImage.isEmpty() && fileManager.isImageFile(profileImage)) {
//                try {
//                    // 썸네일 생성 및 S3 업로드
//                    if (tutorEntity.getProfileThumbFileName() != null) {
//                        fileManager.deleteFile(tutorEntity.getProfileThumbFileName());
//                    }
//                    String thumbUrl = fileManager.createAndUploadThumbnail(profileImage);
//                    tutorEntity.setProfileThumbFileName(thumbUrl); // 썸네일 URL 저장
//
//                    // 원본 이미지 S3 업로드
//                    if (tutorEntity.getProfileFileName() != null) {
//                        fileManager.deleteFile(tutorEntity.getProfileFileName());
//                    }
//                    String fileUrl = fileManager.uploadFile(profileImage);
//                    tutorEntity.setProfileOriginalName(profileImage.getOriginalFilename());
//                    tutorEntity.setProfileFileName(fileUrl); // 원본 URL 저장
//                } catch (IOException e) {
//                    log.error("프로필 이미지 S3 업로드 실패", e);
//                    throw new RuntimeException("프로필 이미지 저장에 실패했습니다.");
//                }
//            }
//
//            if (certificationFile != null && !certificationFile.isEmpty()) {
//                try {
//                    // 원본 이미지 S3 업로드
//                    if (tutorEntity.getCertificationFileName() != null) {
//                        fileManager.deleteFile(tutorEntity.getCertificationFileName());
//                    }
//                    String fileUrl = fileManager.uploadFile(certificationFile);
//                    tutorEntity.setCertificationOriginalName(certificationFile.getOriginalFilename());
//                    tutorEntity.setCertificationFileName(fileUrl); // 원본 URL 저장
//                } catch (IOException e) {
//                    log.error("자격증 파일 S3 업로드 실패", e);
//                    throw new RuntimeException("자격증 파일 저장에 실패했습니다.");
//                }
//            }
//        } catch (Exception e) {
//            log.error("파일 수정 또는 썸네일 생성 중 오류 발생", e);
//            throw new RuntimeException("파일 수정 및 처리에 실패했습니다.", e);
//        }
//    }

    /**
     * 회원 탈퇴
     * @param userId 탈퇴할 회원 ID
     */
    public void deleteUser(String userId) {
        // 1. userEntity 조회
        UserEntity userEntity = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자 정보를 찾을 수 없습니다."));

        String userRole = userEntity.getUserRole();

        // 2. 공통 데이터 삭제 (관심 목록, 블랙리스트)
        favoriteListRepository.deleteByFavoriteListID_StudentId(userId);
        favoriteListRepository.deleteByFavoriteListID_FavoriteTutorId(userId);
        blackListRepository.deleteByBlackListID_TutorId(userId);
        blackListRepository.deleteByBlackListID_BlackUserId(userId);

        // 3. 역할에 따라 다른 데이터 처리
        if ("student".equalsIgnoreCase(userRole)) {
            // [학생 탈퇴 정책]

            // 3-1. 'completed'가 아닌 모든 수업 기록(schedule) 삭제
            scheduleRepository.deleteByStudent_UserIdAndStateIn(userId, Arrays.asList("pending", "approved", "rejected"));

            // 3-2. 학생의 모든 검색 정보(info) 삭제
            infoRepository.deleteByInfoID_UserId(userId);

            // 3-3. 학생 정보(student) 삭제
            userEntity.setStudent(null);
            studentRepository.deleteById(userId);

        } else if ("tutor".equalsIgnoreCase(userRole)) {
            // [튜터 탈퇴 정책]

            // 3-1. 튜터에게 작성된 모든 리뷰(review) 삭제
            reviewRepository.deleteByTutor_UserId(userId);

            // 3-2. 'completed' 가 아닌 모든 수업 기록(schedule) 조회
            List<ScheduleEntity> nonCompletedSchedules = scheduleRepository.findByScheduleSlot_Tutor_UserIdAndStateIn(
                    userId, Arrays.asList("pending", "approved", "rejected")
            );

            // 3-3. 취소/거절된 수업의 slotId 목록을 추출
            List<Integer> slotsToMakeAvailable = nonCompletedSchedules.stream()
                    .map(ScheduleEntity::getSlotId)
                    .collect(Collectors.toList());

            // 3-4. 취소/거절된 수업 기록(Schedule) 삭제
            if (!nonCompletedSchedules.isEmpty()) {
                scheduleRepository.deleteAll(nonCompletedSchedules);
            }

            // 3-5. 해당 슬롯(ScheduleSlot)들을 다시 '예약 가능(1)' 상태로 변경
            if (!slotsToMakeAvailable.isEmpty()) {
                scheduleSlotRepository.updateIsAvailableToTrue(slotsToMakeAvailable);
            }

            // 3-6. 'completed' 수업과 연결되지 않은 모든 나머지 수업 가능 시간(ScheduleSlot) 삭제
            scheduleSlotRepository.deleteUnscheduledSlotsByTutorId(userId);

            // 3-7. 튜터의 모든 검색 정보(info) 삭제
            infoRepository.deleteByInfoID_UserId(userId);

            // 3-8. S3에 저장된 튜터 프로필 및 증명서 파일 삭제
            if (userEntity.getTutor() != null) {
                TutorEntity tutor = userEntity.getTutor();
                try {
                    if (tutor.getProfileFileName() != null) {
                        fileManager.deleteFile(tutor.getProfileFileName());
                    }
                    if (tutor.getProfileThumbFileName() != null) {
                        fileManager.deleteFile(tutor.getProfileThumbFileName());
                    }
                    if (tutor.getCertificationFileName() != null) {
                        fileManager.deleteFile(tutor.getCertificationFileName());
                    }
                } catch (Exception e) {
                    log.error("사용자 탈퇴 중 S3 파일 삭제 실패: {}", userId, e);
                }
            }

            // 3-9. 튜터 정보(tutor) 삭제
            userEntity.setTutor(null);
            tutorRepository.deleteById(userId);
        }

        // 4. User 공통 정보 '소프트 삭제' 처리 (상태 변경 및 개인정보 초기화)
        userEntity.setState("deleted");
        userEntity.setEmail("leave@example.com"); // 개인정보 비식별화
        userEntity.setName("탈퇴한 회원"); // 리뷰 등에서 익명으로 표시될 이름

        userRepository.save(userEntity);

    }
}
