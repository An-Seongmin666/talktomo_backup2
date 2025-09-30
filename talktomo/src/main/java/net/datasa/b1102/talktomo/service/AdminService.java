package net.datasa.b1102.talktomo.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.dto.AlarmDTO;
import net.datasa.b1102.talktomo.domain.dto.MailDTO;
import net.datasa.b1102.talktomo.domain.dto.TutorApplicationDTO;
import net.datasa.b1102.talktomo.domain.dto.TutorUpdateRequestViewDTO;
import net.datasa.b1102.talktomo.domain.entity.TutorEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.TutorRepository;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AdminService {

    private final TutorRepository tutorRepository;
    private final MailService mailService;
    private final AlarmService alarmService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final PasswordEncoder passwordEncoder;
    private final FileManager fileManager; // ✅ FileManager 주입 확인

    // ... (getNewTutorApplications, getPendingEditRequests, getTutorApplicationDetail 메소드는 기존과 동일) ...

    @Transactional(readOnly = true)
    public List<TutorApplicationDTO> getNewTutorApplications() {
        List<TutorEntity> applications = tutorRepository.findByApproval("apply_request");
        return applications.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TutorApplicationDTO> getPendingEditRequests() {
        List<TutorEntity> applications = tutorRepository.findByApproval("edit_request");
        return applications.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TutorApplicationDTO getTutorApplicationDetail(String tutorId) {
        TutorEntity tutor = findTutorById(tutorId);
        return toDto(tutor);
    }


    @Transactional(readOnly = true)
    public TutorUpdateRequestViewDTO getTutorUpdateRequestDetails(String tutorId) {
        TutorEntity tutorEntity = findTutorById(tutorId);
        TutorApplicationDTO originalProfile = toDto(tutorEntity);
        TutorApplicationDTO requestedChanges = null;
        boolean isPasswordChange = false;

        if ("edit_request".equals(tutorEntity.getApproval())) {
            try {
                String updatesJson = tutorEntity.getPendingChanges();
                if (!StringUtils.hasText(updatesJson)) {
                    throw new IllegalStateException("변경 요청 데이터(pending_changes)가 비어있습니다.");
                }

                Map<String, Object> updates = objectMapper.readValue(updatesJson, new TypeReference<>() {});
                isPasswordChange = updates.containsKey("password");

                // ✅ [파일 정보 추가] JSON에 임시 파일 경로가 있다면 requestedChanges DTO에 포함시킵니다.
                requestedChanges = TutorApplicationDTO.builder()
                        .userId(tutorId)
                        .name((String) updates.get("name"))
                        .email((String) updates.get("email"))
                        .language((String) updates.get("language"))
                        .languageAvailable((Boolean) updates.get("languageAvailable"))
                        .introduction((String) updates.get("introduction"))
                        .budget(updates.get("budget") instanceof Number ? ((Number) updates.get("budget")).intValue() : null)
                        .profileFileName((String) updates.get("profileFileName")) // 임시 프로필 사진 경로
                        .certificationFileName((String) updates.get("certificationFileName")) // 임시 자격증 파일 경로
                        .joinTime(tutorEntity.getUser().getJoinTime())
                        .build();

            } catch (Exception e) {
                log.error("정보 수정 내역 파싱 실패: tutorId={}, error={}", tutorId, e.getMessage());
                requestedChanges = TutorApplicationDTO.builder().build();
            }
        }
        return TutorUpdateRequestViewDTO.builder()
                .originalProfile(originalProfile)
                .requestedChanges(requestedChanges)
                .passwordChangeRequested(isPasswordChange)
                .build();
    }

    @Transactional
    public void approveTutorApplication(String tutorId) {
        TutorEntity tutor = findTutorById(tutorId);
        UserEntity user = tutor.getUser();
        String previousStatus = tutor.getApproval();

        // 정보 수정 요청 승인('edit_request')의 경우
        if ("edit_request".equals(previousStatus)) {
            try {
                String updatesJson = tutor.getPendingChanges();
                Map<String, Object> updates = objectMapper.readValue(updatesJson, new TypeReference<>() {});

                // 1. 텍스트 정보 업데이트 (User, Tutor)
                user.setName((String) updates.get("name"));
                user.setEmail((String) updates.get("email"));
                if (updates.containsKey("password")) {
                    user.setPassword((String) updates.get("password"));
                }
                userRepository.save(user);

                tutor.setIntroduction((String) updates.get("introduction"));
                tutor.setLanguage((String) updates.get("language"));
                tutor.setLanguageAvailable((Boolean) updates.get("languageAvailable"));
                tutor.setBudget(updates.get("budget") instanceof Number ? ((Number) updates.get("budget")).intValue() : null);

                // ✅ [파일 승인 처리]
                // 새 프로필 이미지가 있다면
                if (updates.containsKey("profileFileName")) {
                    String tempProfileName = (String) updates.get("profileOriginalName");
                    String tempProfileUrl = (String) updates.get("profileFileName");
                    String tempThumbUrl = (String) updates.get("profileThumbFileName");

                    // 기존 파일(원본, 썸네일)이 있었다면 S3에서 삭제
                    if (StringUtils.hasText(tutor.getProfileFileName())) {
                        fileManager.deleteFile(tutor.getProfileFileName());
                    }
                    if (StringUtils.hasText(tutor.getProfileThumbFileName())) {
                        fileManager.deleteFile(tutor.getProfileThumbFileName());
                    }

                    // 임시 파일을 최종 경로로 이동(복사+삭제)하고 새 URL을 저장
                    String finalProfileUrl = fileManager.moveFile(tempProfileUrl, "profiles/");
                    String finalThumbUrl = fileManager.moveFile(tempThumbUrl, "profiles/");
                    tutor.setProfileOriginalName(tempProfileName);
                    tutor.setProfileFileName(finalProfileUrl);
                    tutor.setProfileThumbFileName(finalThumbUrl);
                }

                // 새 자격증 파일이 있다면
                if (updates.containsKey("certificationFileName")) {
                    String tempCertName = (String) updates.get("certificationOriginalName");
                    String tempCertUrl = (String) updates.get("certificationFileName");
                    if (StringUtils.hasText(tutor.getCertificationFileName())) {
                        fileManager.deleteFile(tutor.getCertificationFileName());
                    }
                    String finalCertUrl = fileManager.moveFile(tempCertUrl, "certifications/");
                    tutor.setCertificationOriginalName(tempCertName);
                    tutor.setCertificationFileName(finalCertUrl);
                }

                tutor.setPendingChanges(null);

            } catch (Exception e) {
                log.error("정보 수정 승인 처리 중 오류 발생: {}", tutorId, e);
                throw new RuntimeException("정보 수정 승인 처리에 실패했습니다.", e);
            }
        }

        tutor.setApproval("normal");
        tutorRepository.save(tutor);

        String message = "apply_request".equals(previousStatus)
                ? "귀하의 튜터 신청이 승인되었습니다."
                : "요청하신 프로필 정보 수정이 승인되었습니다.";
        String alarmMessage = "apply_request".equals(previousStatus)
                ? "튜터 등록이 승인되었습니다."
                : "요청하신 프로필 정보 수정이 완료되었습니다.";

        sendNotification(tutor.getTutorId(), "튜터 관련 요청 승인 완료", message);
        sendAlarm(tutor.getTutorId(), alarmMessage, "SUCCESS", "/mypage");
    }

    public void rejectNewTutorApplication(String tutorId) {
        TutorEntity tutor = findTutorById(tutorId);
        userRepository.delete(tutor.getUser());
    }

    @Transactional
    public void rejectTutorEditRequest(String tutorId) {
        TutorEntity tutor = findTutorById(tutorId);

        // ✅ [파일 거절 처리]
        try {
            String updatesJson = tutor.getPendingChanges();
            if (StringUtils.hasText(updatesJson)) {
                Map<String, Object> updates = objectMapper.readValue(updatesJson, new TypeReference<>() {});

                // 임시 폴더에 업로드되었던 새 파일들만 S3에서 삭제합니다.
                if (updates.containsKey("profileFileName")) {
                    fileManager.deleteFile((String) updates.get("profileFileName"));
                }
                if (updates.containsKey("profileThumbFileName")) {
                    fileManager.deleteFile((String) updates.get("profileThumbFileName"));
                }
                if (updates.containsKey("certificationFileName")) {
                    fileManager.deleteFile((String) updates.get("certificationFileName"));
                }
            }
        } catch (Exception e) {
            log.error("정보 수정 거절(임시 파일 삭제) 중 오류 발생: {}", e.getMessage());
        } finally {
            // 원본 데이터는 건드리지 않고, 임시 데이터와 상태만 원래대로 되돌립니다.
            tutor.setPendingChanges(null);
            tutor.setApproval("normal");
            tutorRepository.save(tutor);
        }

        String reason = "요청하신 정보 수정이 관리자 검토 후 거절되었습니다.";
        sendNotification(tutor.getTutorId(), "프로필 정보 수정 요청 거절", reason);
        sendAlarm(tutor.getTutorId(), "프로필 정보 수정 요청이 거절되었습니다.", "WARNING", "/mypage");
    }

    private TutorEntity findTutorById(String tutorId) {
        return tutorRepository.findById(tutorId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 튜터 신청입니다: " + tutorId));
    }

    private void sendNotification(String recipientId, String title, String content) {
        MailDTO mail = MailDTO.builder().receiver(recipientId).type("admin").title(title).content(content).build();
        mailService.sendMail(mail, "admin");
    }

    private void sendAlarm(String userId, String message, String type, String url) {
        AlarmDTO alarm = AlarmDTO.builder().message(message).type(type).url(url).build();
        alarmService.send(userId, alarm);
    }

    private TutorApplicationDTO toDto(TutorEntity entity) {
        return TutorApplicationDTO.builder()
                .userId(entity.getTutorId())
                .name(entity.getUser().getName())
                .email(entity.getUser().getEmail())
                .joinTime(entity.getUser().getJoinTime())
                .introduction(entity.getIntroduction())
                .language(entity.getLanguage())
                .languageAvailable(entity.isLanguageAvailable())
                .approval(entity.getApproval())
                .budget(entity.getBudget())
                .profileFileName(entity.getProfileFileName())
                .certificationFileName(entity.getCertificationFileName())
                // 썸네일 정보도 DTO에 포함시킬 수 있습니다. 필요하다면 TutorApplicationDTO에 필드 추가 후 아래 주석 해제
                // .profileThumbFileName(entity.getProfileThumbFileName())
                .build();
    }
}
