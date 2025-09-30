package net.datasa.b1102.talktomo.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.dto.BlackListDTO;
import net.datasa.b1102.talktomo.domain.dto.FavoriteListDTO;
import net.datasa.b1102.talktomo.domain.dto.PageDTO;
import net.datasa.b1102.talktomo.domain.dto.TutorSearchResultDTO;
import jakarta.persistence.Tuple;
import net.datasa.b1102.talktomo.repository.TutorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import net.datasa.b1102.talktomo.domain.entity.*;
import net.datasa.b1102.talktomo.repository.BlackListRepository;
import net.datasa.b1102.talktomo.repository.FavoriteListRepository;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 관심튜터, 학생 블랙리스트 관련 Service
 */
@RequiredArgsConstructor
@Service
@Transactional
@Slf4j
public class ListService {
    private final FavoriteListRepository favoriteListRepository;
    private final BlackListRepository blackListRepository;
    private final UserRepository userRepository;
    private final TutorRepository tutorRepository;

    /**
     * 관심 튜터 추가
     * @param favoriteListDTO 학생 및 튜터 ID를 포함하는 DTO
     */
    public void addFavoriteTutor(FavoriteListDTO favoriteListDTO) {
        UserEntity student = userRepository.findById(favoriteListDTO.getStudentId())
                .orElseThrow(() -> new EntityNotFoundException("해당 ID의 학생을 찾을 수 없습니다: " + favoriteListDTO.getStudentId()));
        UserEntity tutor = userRepository.findById(favoriteListDTO.getFavoriteTutorId())
                .orElseThrow(() -> new EntityNotFoundException("해당 ID의 튜터를 찾을 수 없습니다: " + favoriteListDTO.getFavoriteTutorId()));

        FavoriteListID favoriteListID = new FavoriteListID(student.getUserId(), tutor.getUserId());
        if (favoriteListRepository.existsById(favoriteListID)) {
            throw new IllegalStateException("튜터가 이미 관심 목록에 있습니다.");
        }

        FavoriteListEntity favoriteListEntity = FavoriteListEntity.builder()
                .favoriteListID(favoriteListID)
                .student(student)
                .favoriteTutor(tutor)
                .build();
        favoriteListRepository.save(favoriteListEntity);
    }

    /**
     * 관심 튜터 제거
     * @param favoriteListDTO 학생 및 튜터 ID를 포함하는 DTO
     */
    public void removeFavoriteTutor(FavoriteListDTO favoriteListDTO) {
        FavoriteListID favoriteListID = new FavoriteListID(favoriteListDTO.getStudentId(), favoriteListDTO.getFavoriteTutorId());
        if (!favoriteListRepository.existsById(favoriteListID)) {
            throw new EntityNotFoundException("관심 목록에서 해당 항목을 찾을 수 없습니다.");
        }
        favoriteListRepository.deleteById(favoriteListID);
    }

    /**
     * 관심 튜터 조회
     * @param studentId 학생의 ID
     * @return 해당 학생의 관심 튜터 DTO 목록
     */
    @Transactional(readOnly = true)
    public List<FavoriteListDTO> getFavoriteTutors(String studentId) {
        List<FavoriteListEntity> favorites = favoriteListRepository.findByStudent_UserId(studentId);
        return favorites.stream()
                .map(entity -> new FavoriteListDTO(entity.getStudent().getUserId(), entity.getFavoriteTutor().getUserId()))
                .collect(Collectors.toList());
    }

    /**
     * 튜터의 블랙리스트에 학생 추가
     * @param blackListDTO 튜터 및 학생 ID를 포함하는 DTO
     */
    public void addStudentToBlacklist(BlackListDTO blackListDTO) {
        UserEntity tutor = userRepository.findById(blackListDTO.getTutorId())
                .orElseThrow(() -> new EntityNotFoundException("해당 ID의 튜터를 찾을 수 없습니다: " + blackListDTO.getTutorId()));
        UserEntity blackStudent = userRepository.findById(blackListDTO.getBlackUserId())
                .orElseThrow(() -> new EntityNotFoundException("블랙리스트에 추가할 학생을 찾을 수 없습니다: " + blackListDTO.getBlackUserId()));

        BlackListID blackListID = new BlackListID(tutor.getUserId(), blackStudent.getUserId());
        if (blackListRepository.existsById(blackListID)) {
            throw new IllegalStateException("학생이 이미 블랙리스트에 있습니다.");
        }

        BlackListEntity blackListEntity = BlackListEntity.builder()
                .blackListID(blackListID)
                .tutor(tutor)
                .blackUser(blackStudent)
                .build();
        blackListRepository.save(blackListEntity);
    }

    /**
     * 튜터의 블랙리스트에서 학생을 제거합니다.
     * @param blackListDTO 튜터 및 학생 ID를 포함하는 DTO
     */
    public void removeStudentFromBlacklist(BlackListDTO blackListDTO) {
        BlackListID blackListID = new BlackListID(blackListDTO.getTutorId(), blackListDTO.getBlackUserId());
        if (!blackListRepository.existsById(blackListID)) {
            throw new EntityNotFoundException("블랙리스트에서 해당 항목을 찾을 수 없습니다.");
        }
        blackListRepository.deleteById(blackListID);
    }

    /**
     * 특정 튜터의 블랙리스트에 있는 모든 학생을 조회합니다.
     * @param tutorId 튜터의 ID
     * @return 블랙리스트에 있는 학생을 나타내는 DTO 목록
     */
    @Transactional(readOnly = true)
    public List<BlackListDTO> getBlacklist(String tutorId) {
        List<BlackListEntity> blacklist = blackListRepository.findByTutor_UserId(tutorId);
        return blacklist.stream()
                .map(entity -> new BlackListDTO(entity.getTutor().getUserId(), entity.getBlackUser().getUserId()))
                .collect(Collectors.toList());
    }

    /**
     * [수정] 학생의 관심 튜터 목록을 페이징하여 조회하는 메서드
     * @param studentId 학생 ID
     * @param pageable 페이징 정보
     * @return TutorSearchResultDTO로 변환된 PageDTO 객체
     */
    @Transactional(readOnly = true)
    public PageDTO<TutorSearchResultDTO> getFavoriteTutorsPaginated(String studentId, Pageable pageable) {
        // 1. 학생의 관심 튜터 목록을 Page 객체로 조회합니다.
        Page<FavoriteListEntity> favoritesPage = favoriteListRepository.findByStudent_UserId(studentId, pageable);

        // 2. 관심 튜터가 없으면 빈 페이지 정보를 담은 DTO를 반환합니다.
        if (favoritesPage.isEmpty()) {
            return new PageDTO<>(Collections.emptyList(), pageable.getPageNumber(), 0, 0L, true, true);
        }

        // 3. 조회된 FavoriteListEntity에서 tutorId 목록을 추출합니다.
        List<String> tutorIds = favoritesPage.getContent().stream()
                .map(fav -> fav.getFavoriteTutor().getUserId())
                .collect(Collectors.toList());

        // 4. DB에서 튜터 정보를 순서 없이 가져옵니다.
        List<Tuple> tutorTuples = tutorRepository.findTutorsWithRatingsByIds(tutorIds);

        // 5. 빠른 조회를 위해 튜터 ID를 key로 하는 Map을 만듭니다.
        Map<String, TutorSearchResultDTO> tutorDtoMap = tutorTuples.stream()
                .map(this::convertTupleToSearchResultDTO)
                .collect(Collectors.toMap(TutorSearchResultDTO::getTutorId, Function.identity()));

        // 6. 원래의 tutorIds 순서대로 DTO 리스트를 다시 만듭니다.
        List<TutorSearchResultDTO> sortedDtoList = tutorIds.stream()
                .map(tutorDtoMap::get)
                .filter(Objects::nonNull) // 혹시 모를 null 값 제거
                .collect(Collectors.toList());

        // 7. 최종적으로 PageDTO에 정렬된 리스트를 담아 반환합니다.
        return new PageDTO<>(
                sortedDtoList,
                favoritesPage.getNumber(),
                favoritesPage.getTotalPages(),
                favoritesPage.getTotalElements(),
                favoritesPage.isFirst(),
                favoritesPage.isLast()
        );
    }

    /**
     * [추가] Tuple을 TutorSearchResultDTO로 변환하는 헬퍼 메서드
     */
    private TutorSearchResultDTO convertTupleToSearchResultDTO(Tuple tuple) {
        TutorEntity tutor = tuple.get("tutor", TutorEntity.class);
        Double avgRating = tuple.get("avgRating", Double.class);

        TutorSearchResultDTO dto = new TutorSearchResultDTO();
        dto.setTutorId(tutor.getTutorId());
        dto.setName(tutor.getUser().getName());
        dto.setProfileThumbFileName(tutor.getProfileThumbFileName());
        dto.setIntroduction(tutor.getIntroduction());
        dto.setBudget(tutor.getBudget());
        dto.setAverageRating(avgRating != null ? avgRating : 0.0);
        return dto;
    }
}
