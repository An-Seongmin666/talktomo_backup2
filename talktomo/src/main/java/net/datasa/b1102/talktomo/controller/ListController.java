package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.BlackListDTO;
import net.datasa.b1102.talktomo.domain.dto.FavoriteListDTO;
import net.datasa.b1102.talktomo.domain.dto.PageDTO;
import net.datasa.b1102.talktomo.domain.dto.TutorSearchResultDTO;
import net.datasa.b1102.talktomo.security.AuthenticatedUser;
import net.datasa.b1102.talktomo.service.ListService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 관심 목록 및 블랙리스트와 같은 멤버 상호작용을 관리하기 위한 컨트롤러
 */
@RestController
@RequiredArgsConstructor
public class ListController {

    private final ListService listService;

    /**
     * 관심 튜터 추가
     * @param favoriteListDTO 학생 ID와 관심 튜터로 등록할 튜터 ID를 포함하는 DTO
     * @return 작업 성공을 나타내는 ResponseEntity
     */
    @PostMapping(PathConstants.FAVOR_LIST)
    public ResponseEntity<Void> addFavoriteTutor(@RequestBody FavoriteListDTO favoriteListDTO) {
        listService.addFavoriteTutor(favoriteListDTO);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * 관심 튜터 취소
     * @param favoriteListDTO 학생 ID와 제거할 튜터 ID를 포함하는 DTO
     * @return 작업 성공을 나타내는 ResponseEntity
     */
    @DeleteMapping(PathConstants.FAVOR_LIST)
    public ResponseEntity<Void> removeFavoriteTutor(@RequestBody FavoriteListDTO favoriteListDTO) {
        listService.removeFavoriteTutor(favoriteListDTO);
        return ResponseEntity.ok().build();
    }

    /**
     * 관심 튜터 조회
     * @param studentId 학생 ID
     * @return 해당 학생의 관심 튜터 목록을 포함하는 ResponseEntity
     */
    @GetMapping(PathConstants.FAVOR_LIST + "/{studentId}")
    public ResponseEntity<List<FavoriteListDTO>> getFavoriteTutors(@PathVariable String studentId) {
        List<FavoriteListDTO> favoriteTutors = listService.getFavoriteTutors(studentId);
        return ResponseEntity.ok(favoriteTutors);
    }

    /**
     * 블랙리스트에 학생 추가
     * @param blackListDTO 튜터 ID와 블랙리스트에 추가할 학생 ID를 포함하는 DTO
     * @return 작업 성공을 나타내는 ResponseEntity
     */
    @PostMapping(PathConstants.BLACK_LIST)
    public ResponseEntity<Void> addStudentToBlacklist(@RequestBody BlackListDTO blackListDTO) {
        listService.addStudentToBlacklist(blackListDTO);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * 블랙리스트에서 학생을 제거
     * @param blackListDTO 튜터 ID와 제거할 학생 ID를 포함하는 DTO
     * @return 작업 성공을 나타내는 ResponseEntity
     */
    @DeleteMapping(PathConstants.BLACK_LIST)
    public ResponseEntity<Void> removeStudentFromBlacklist(@RequestBody BlackListDTO blackListDTO) {
        listService.removeStudentFromBlacklist(blackListDTO);
        return ResponseEntity.ok().build();
    }

    /**
     * 학생의 블랙리스트 여부 조회
     * @param tutorId 튜터 ID
     * @return 블랙리스트에 있는 학생 목록을 포함하는 ResponseEntity
     */
    @GetMapping(PathConstants.BLACK_LIST + "/{tutorId}")
    public ResponseEntity<List<BlackListDTO>> getBlacklist(@PathVariable String tutorId) {
        List<BlackListDTO> blacklist = listService.getBlacklist(tutorId);
        return ResponseEntity.ok(blacklist);
    }

    /**
     * [수정] 학생의 관심 튜터 목록을 페이징하여 반환하는 API
     * @return 페이징된 TutorSearchResultDTO를 담은 PageDTO
     */
    @GetMapping("/api/list/favorites/paginated")
    public ResponseEntity<PageDTO<TutorSearchResultDTO>> getFavoriteTutorsPaginated( // [수정] 반환타입 Page -> PageDTO
                                                                                     @AuthenticationPrincipal AuthenticatedUser user,
                                                                                     @PageableDefault(size = 2) Pageable pageable) {

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        // [수정] 서비스 호출 결과는 이제 PageDTO 타입입니다.
        PageDTO<TutorSearchResultDTO> favoriteTutors = listService.getFavoriteTutorsPaginated(user.getId(), pageable);
        return ResponseEntity.ok(favoriteTutors);
    }
}
