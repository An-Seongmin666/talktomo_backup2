package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.FavoriteListDTO;
import net.datasa.b1102.talktomo.domain.dto.SearchCriteriaDTO;
import net.datasa.b1102.talktomo.domain.dto.SearchInfoDTO;
import net.datasa.b1102.talktomo.domain.dto.TutorSearchResultDTO;
import net.datasa.b1102.talktomo.service.ListService;
import net.datasa.b1102.talktomo.service.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;
    private final ListService listService;

    @GetMapping(PathConstants.TUTOR_SEARCH)
    public String searchTutorPage(
            // ▼▼▼▼▼ [수정] 검색 수행 여부를 판단하기 위한 파라미터 추가 ▼▼▼▼▼
            @RequestParam(name = "perform_search", required = false) String performSearch,
            // ▲▲▲▲▲ [수정] 검색 수행 여부를 판단하기 위한 파라미터 추가 ▲▲▲▲▲
            @RequestParam(name = "language", required = false) String language,
            @RequestParam(name = "languageOther", required = false) Boolean languageOther,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate,
            @RequestParam(name = "goals", required = false) List<String> goals,
            @RequestParam(name = "subjects", required = false) List<String> subjects,
            @RequestParam(name = "levels", required = false) List<String> levels,
            @RequestParam(name = "budgetBottom", required = false) Integer budgetBottom,
            @RequestParam(name = "budgetTop", required = false) Integer budgetTop,
            @RequestParam(name = "startTime", required = false) String startTime,
            @RequestParam(name = "endTime", required = false) String endTime,
            @RequestParam(name = "days", required = false) List<String> days,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        String studentId = userDetails.getUsername();

        SearchCriteriaDTO criteria = SearchCriteriaDTO.builder()
                .language(language)
                .languageOther(languageOther != null && languageOther)
                .startDate(startDate)
                .endDate(endDate)
                .goals(goals)
                .subjects(subjects)
                .levels(levels)
                .budgetBottom(budgetBottom)
                .budgetTop(budgetTop)
                .startTime(startTime)
                .endTime(endTime)
                .days(days)
                .build();

        // ▼▼▼▼▼ [수정] 검색 수행 여부 판단 로직 변경 ▼▼▼▼▼
        if (performSearch != null) {
            // 검색 버튼을 눌렀을 때: 현재 요청의 필터값을 저장하고 그 기준으로 검색
            searchService.saveSearchCriteriaForStudent(studentId, criteria);
        } else {
            // 페이지에 처음 진입했을 때: 저장된 필터값을 불러와서 기준으로 설정
            criteria = searchService.getSavedSearchCriteriaForStudent(studentId);
        }
        // ▲▲▲▲▲ [수정] 검색 수행 여부 판단 로직 변경 ▲▲▲▲▲

        List<TutorSearchResultDTO> tutorResults = searchService.searchTutorsByCriteria(criteria, "rating");

        // ▼▼▼▼▼ [수정] 추천 튜터 표시 조건 변경 ▼▼▼▼▼
        if (tutorResults.isEmpty() && performSearch != null) {
            model.addAttribute("recommendedTutors", searchService.getRecommendedTutors(criteria.getLanguage()));
        }
        // ▲▲▲▲▲ [수정] 추천 튜터 표시 조건 변경 ▲▲▲▲▲

        Set<String> favoriteTutorIds = listService.getFavoriteTutors(studentId)
                .stream()
                .map(FavoriteListDTO::getFavoriteTutorId)
                .collect(Collectors.toSet());

        model.addAttribute("tutorResults", tutorResults);
        model.addAttribute("criteria", criteria);
        model.addAttribute("allCodes", searchService.getAllCodes());
        model.addAttribute("favoriteTutorIds", favoriteTutorIds);

        return "search";
    }

    @PostMapping(PathConstants.SEARCH_INFO)
    public ResponseEntity<?> updateSearchInfo(@RequestBody SearchInfoDTO searchInfoDTO, @AuthenticationPrincipal UserDetails userDetails) {
        String userId = userDetails.getUsername();
        searchService.updateSearchInfo(userId, searchInfoDTO.getInfoList());
        return ResponseEntity.ok().build();
    }

    // 비동기 정렬을 위한 API 엔드포인트
    @GetMapping("/api/search/tutors")
    @ResponseBody
    public ResponseEntity<List<TutorSearchResultDTO>> searchTutorsApi(
            @ModelAttribute SearchCriteriaDTO criteria,
            @RequestParam(name = "sort", defaultValue = "rating") String sort) { // 정렬 파라미터 추가

        List<TutorSearchResultDTO> tutorResults = searchService.searchTutorsByCriteria(criteria, sort); // 서비스 호출 시 sort 파라미터 전달
        return ResponseEntity.ok(tutorResults);
    }
}

