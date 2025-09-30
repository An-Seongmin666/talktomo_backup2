package net.datasa.b1102.talktomo.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.Tuple;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.dto.CodeDTO;
import net.datasa.b1102.talktomo.domain.dto.InfoDTO;
import net.datasa.b1102.talktomo.domain.dto.SearchCriteriaDTO;
import net.datasa.b1102.talktomo.domain.dto.TutorSearchResultDTO;
import net.datasa.b1102.talktomo.domain.entity.*;
import net.datasa.b1102.talktomo.repository.*;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SearchService {

    private final InfoRepository infoRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TutorRepository tutorRepository;
    private final CodeRepository codeRepository;
    // ▼▼▼▼▼ [추가] 다국어 처리를 위한 MessageSource 주입 ▼▼▼▼▼
    private final MessageSource messageSource;

    @Transactional
    public List<TutorSearchResultDTO> searchTutorsByCriteria(SearchCriteriaDTO criteria, String sort) {
        if (StringUtils.hasText(criteria.getStartTime()) && StringUtils.hasText(criteria.getEndTime())) {
            List<Integer> hourInt = new ArrayList<>();
            int start = Integer.parseInt(criteria.getStartTime());
            int end = Integer.parseInt(criteria.getEndTime());
            if (start <= end) {
                for (int i = start; i <= end; i++) hourInt.add(i);
            } else {
                for (int i = start; i <= 23; i++) hourInt.add(i);
                for (int i = 0; i <= end; i++) hourInt.add(i);
            }
            criteria.setHours(hourInt);
        }

        List<Tuple> foundTutors = tutorRepository.searchByCriteria(criteria, sort);

        // ▼▼▼▼▼ [추가] 검색된 튜터들의 태그 정보를 조회하고 DTO에 추가하는 로직 ▼▼▼▼▼
        if (foundTutors.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> tutorIds = foundTutors.stream()
                .map(tuple -> tuple.get("tutor", TutorEntity.class).getTutorId())
                .collect(Collectors.toList());

        List<String> tagGroups = Arrays.asList("goal", "subject", "level");
        List<InfoEntity> allInfos = infoRepository.findByInfoID_UserIdInAndInfoID_CodeGroupIn(tutorIds, tagGroups);

        Map<String, List<String>> tagsByTutorId = allInfos.stream()
                .collect(Collectors.groupingBy(
                        info -> info.getInfoID().getUserId(),
                        Collectors.mapping(this::getLocalizedTagName, Collectors.toList())
                ));

        return foundTutors.stream()
                .map(tuple -> convertTupleToSearchResultDTO(tuple, tagsByTutorId))
                .collect(Collectors.toList());
        // ▲▲▲▲▲ [추가] 검색된 튜터들의 태그 정보를 조회하고 DTO에 추가하는 로직 ▲▲▲▲▲
    }

    @Transactional(readOnly = true)
    public List<TutorSearchResultDTO> getRecommendedTutors(String language) {
        List<Tuple> recommendedTutors = tutorRepository.findRecommendedTutors(language);
        // ▼▼▼▼▼ [수정] 추천 튜터 조회 시에도 태그 정보를 포함하도록 로직 확장 ▼▼▼▼▼
        if (recommendedTutors.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> tutorIds = recommendedTutors.stream()
                .map(tuple -> tuple.get("tutor", TutorEntity.class).getTutorId())
                .collect(Collectors.toList());
        List<String> tagGroups = Arrays.asList("goal", "subject", "level");
        List<InfoEntity> allInfos = infoRepository.findByInfoID_UserIdInAndInfoID_CodeGroupIn(tutorIds, tagGroups);
        Map<String, List<String>> tagsByTutorId = allInfos.stream()
                .collect(Collectors.groupingBy(
                        info -> info.getInfoID().getUserId(),
                        Collectors.mapping(this::getLocalizedTagName, Collectors.toList())
                ));

        return recommendedTutors.stream()
                .map(tuple -> convertTupleToSearchResultDTO(tuple, tagsByTutorId))
                .collect(Collectors.toList());
        // ▲▲▲▲▲ [수정] 추천 튜터 조회 시에도 태그 정보를 포함하도록 로직 확장 ▲▲▲▲▲
    }

    public SearchCriteriaDTO getSavedSearchCriteriaForStudent(String studentId) {
        StudentEntity student = studentRepository.findById(studentId)
                .orElseThrow(() -> new EntityNotFoundException("Student not found with id: " + studentId));

        List<InfoEntity> infos = infoRepository.findAllByUserId(studentId);
        Map<String, List<String>> infoMap = infos.stream()
                .collect(Collectors.groupingBy(
                        info -> info.getInfoID().getCodeGroup(),
                        Collectors.mapping(info -> info.getInfoID().getCodeDetail(), Collectors.toList())
                ));

        return SearchCriteriaDTO.builder()
                .language(student.getLanguage())
                .languageOther(student.isLanguageOther())
                .budgetBottom(student.getBudgetBottom())
                .budgetTop(student.getBudgetTop())
                .goals(infoMap.get("goal"))
                .subjects(infoMap.get("subject"))
                .levels(infoMap.get("level"))
                .days(infoMap.get("day"))
                .startTime(infoMap.getOrDefault("time", new ArrayList<>()).stream().map(t -> t.substring(1)).min(String::compareTo).orElse("0"))
                .endTime(infoMap.getOrDefault("time", new ArrayList<>()).stream().map(t -> t.substring(1)).max(String::compareTo).orElse("23"))
                .build();
    }

    @Transactional
    public void saveSearchCriteriaForStudent(String studentId, SearchCriteriaDTO criteria) {
        UserEntity user = userRepository.findById(studentId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + studentId));

        StudentEntity student = studentRepository.findById(studentId)
                .orElseThrow(() -> new EntityNotFoundException("Student not found with id: " + studentId));

        student.setBudgetBottom(criteria.getBudgetBottom());
        student.setBudgetTop(criteria.getBudgetTop());
        studentRepository.save(student);

        List<String> searchCodeGroups = Arrays.asList("goal", "subject", "level", "day", "time");
        infoRepository.deleteByInfoID_UserIdAndInfoID_CodeGroupIn(studentId, searchCodeGroups);

        List<InfoEntity> newInfos = new ArrayList<>();
        if (criteria.getGoals() != null) criteria.getGoals().forEach(detail -> newInfos.add(createInfoEntity(user, "goal", detail)));
        if (criteria.getSubjects() != null) criteria.getSubjects().forEach(detail -> newInfos.add(createInfoEntity(user, "subject", detail)));
        if (criteria.getLevels() != null) criteria.getLevels().forEach(detail -> newInfos.add(createInfoEntity(user, "level", detail)));
        if (criteria.getDays() != null) criteria.getDays().forEach(detail -> newInfos.add(createInfoEntity(user, "day", detail)));

        if (StringUtils.hasText(criteria.getStartTime()) && StringUtils.hasText(criteria.getEndTime())) {
            int start = Integer.parseInt(criteria.getStartTime());
            int end = Integer.parseInt(criteria.getEndTime());
            if (start <= end) {
                for (int i = start; i <= end; i++) newInfos.add(createInfoEntity(user, "time", "T" + String.format("%02d", i)));
            } else {
                for (int i = start; i <= 23; i++) newInfos.add(createInfoEntity(user, "time", "T" + String.format("%02d", i)));
                for (int i = 0; i <= end; i++) newInfos.add(createInfoEntity(user, "time", "T" + String.format("%02d", i)));
            }
        }
        infoRepository.saveAll(newInfos);
    }

    @Transactional
    public void updateSearchInfo(String userId, List<InfoDTO> infoList) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));

        List<String> managedCodeGroups = Arrays.asList("goal", "subject", "level");
        infoRepository.deleteByInfoID_UserIdAndInfoID_CodeGroupIn(userId, managedCodeGroups);

        if (infoList != null && !infoList.isEmpty()) {
            List<InfoEntity> newInfos = infoList.stream()
                    .map(dto -> InfoEntity.builder()
                            .infoID(new InfoID(user.getUserId(), dto.getCodeGroup(), dto.getCodeDetail()))
                            .user(user)
                            .build())
                    .collect(Collectors.toList());
            infoRepository.saveAll(newInfos);
        }
    }

    private InfoEntity createInfoEntity(UserEntity user, String group, String detail) {
        return InfoEntity.builder()
                .infoID(new InfoID(user.getUserId(), group, detail))
                .user(user)
                .build();
    }

    // ▼▼▼▼▼ [수정] Tuple 변환 메소드에 태그 맵을 인자로 받도록 변경 ▼▼▼▼▼
    private TutorSearchResultDTO convertTupleToSearchResultDTO(Tuple tuple, Map<String, List<String>> tagsByTutorId) {
        TutorEntity tutor = tuple.get("tutor", TutorEntity.class);
        Double avgRating = tuple.get("avgRating", Double.class);

        TutorSearchResultDTO dto = new TutorSearchResultDTO();
        dto.setTutorId(tutor.getTutorId());
        dto.setName(tutor.getUser().getName());
        dto.setProfileThumbFileName(tutor.getProfileThumbFileName());
        dto.setIntroduction(tutor.getIntroduction());
        dto.setBudget(tutor.getBudget());
        dto.setAverageRating(avgRating != null ? avgRating : 0.0);
        // 해당 튜터의 태그 목록을 DTO에 설정
        dto.setTags(tagsByTutorId.getOrDefault(tutor.getTutorId(), Collections.emptyList()));
        return dto;
    }

    // ▼▼▼▼▼ [추가] InfoEntity를 국제화된 태그 이름(문자열)으로 변환하는 헬퍼 메소드 ▼▼▼▼▼
    private String getLocalizedTagName(InfoEntity info) {
        String code = "mypage.code." + info.getInfoID().getCodeGroup() + "." + info.getInfoID().getCodeDetail();
        return messageSource.getMessage(code, null, info.getInfoID().getCodeDetail(), LocaleContextHolder.getLocale());
    }


    public Map<String, List<CodeDTO>> getAllCodes() {
        List<CodeEntity> allCodes = codeRepository.findAll();
        return allCodes.stream()
                .collect(Collectors.groupingBy(
                        code -> code.getCodeID().getCodeGroup(),
                        Collectors.mapping(CodeDTO::toDTO, Collectors.toList())
                ));
    }

    public List<InfoDTO> getMyInfos(String userId) {
        List<InfoEntity> myInfoEntities = infoRepository.findAllByUserId(userId);
        return myInfoEntities.stream()
                .map(entity -> new InfoDTO(
                        entity.getInfoID().getUserId(),
                        entity.getInfoID().getCodeGroup(),
                        entity.getInfoID().getCodeDetail()
                ))
                .collect(Collectors.toList());
    }
}

