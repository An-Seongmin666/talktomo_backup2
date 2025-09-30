package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.*;
import net.datasa.b1102.talktomo.security.AuthenticatedUser;
import net.datasa.b1102.talktomo.service.MemberService;
import net.datasa.b1102.talktomo.service.SearchService;
import net.datasa.b1102.talktomo.service.StripeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 회원 가입, 관리, 탈퇴 관련 Controller
 */
@Slf4j
@RequiredArgsConstructor
@Controller
public class MemberController {
    private final MemberService memberService;
    private final SearchService searchService;
    private final StripeService stripeService;

    /**
     * ✅ [추가] 회원가입 시 ID 중복 확인을 위한 API
     * @param userId 검사할 사용자 ID
     * @return 사용 가능 여부를 담은 ResponseEntity (JSON)
     */
    @GetMapping("/join/checkId")
    @ResponseBody // JSON 형태의 데이터를 반환하기 위해 필요
    public ResponseEntity<Map<String, Boolean>> checkId(@RequestParam("id") String userId) {
        boolean isAvailable = !memberService.isIdExists(userId);
        // isIdExists가 true(존재함)이면 isAvailable은 false(사용불가)
        return ResponseEntity.ok(Map.of("available", isAvailable));
    }

    @GetMapping(PathConstants.JOIN)
    public String joinPage() {
        return "join"; // join.html
    }

    /**
     * 통합 회원가입 폼 제출을 처리하는 POST 엔드포인트.
     * @ModelAttribute 를 사용하여 폼 데이터와 파일을 함께 받습니다.
     */
    @PostMapping(PathConstants.JOIN)
    public String processJoin(
            @ModelAttribute JoinDTO dto,
            @RequestParam(value = "profileImage", required = false) MultipartFile profileImage,
            @RequestParam(value = "certificationFile", required = false) MultipartFile certificationFile,
            Model model
    ) {
        try {
            memberService.join(dto, profileImage, certificationFile);
            return "redirect:/login"; // 성공 시 로그인 페이지로 리다이렉트
        } catch (Exception e) {
            log.error("회원가입 처리 중 오류 발생", e);
            model.addAttribute("errorMessage", "회원가입 중 오류가 발생했습니다: " + e.getMessage());
            return "join"; // 실패 시 에러 메시지와 함께 다시 회원가입 페이지를 보여줌
        }
    }

//  ((회원가입 메서드 일원화로 주석처리 차후 문제 없을 시 삭제 예정))
//    // 공통 정보 가입 (JSON 요청/응답)
//    @PostMapping(PathConstants.COMMON_JOIN)
//    public ResponseEntity<?> signUpUser(@RequestBody UserDTO userDTO) {
//        try {
//            memberService.userJoin(userDTO);
//            Map<String, String> response = Map.of(
//                    "message", "공통 정보 가입 완료",
//                    "userId", userDTO.getUserId(),
//                    "userRole", userDTO.getUserRole()
//            );
//            return ResponseEntity.ok(response);
//        } catch (IllegalArgumentException e) {
//            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
//        }
//    }
//
//    @GetMapping(PathConstants.STUDENT_JOIN)
//    public String signUpStudent() {
//        return "joinStudent";
//    }
//
//    @GetMapping(PathConstants.TUTOR_JOIN)
//    public String home() {
//        return "joinTutor";
//    }
//
//    // 학생 추가 정보 가입 (JSON 요청/응답)
//    @PostMapping(PathConstants.STUDENT_JOIN)
//    public ResponseEntity<?> signUpStudent(@RequestBody StudentDTO studentDTO) {
//        try {
//            memberService.studentJoin(studentDTO);
//            return ResponseEntity.ok(Map.of("message", "학생 회원가입이 최종 완료되었습니다."));
//        } catch (IllegalArgumentException e) {
//            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
//        }
//    }
//
//    // 튜터 추가 정보 가입 (FormData 요청/응답)
//    @PostMapping(PathConstants.TUTOR_JOIN)
//    public ResponseEntity<?> signUpTutor(
//            @ModelAttribute TutorDTO tutorDTO,
//            @RequestParam(value = "profileImage", required = false) MultipartFile profileImage,
//            @RequestParam(value = "certificationFile", required = false) MultipartFile certificationFile
//    ) {
//        try {
//            // 이 서비스 메소드는 파일을 다루므로 IOException을 던질 수 있습니다.
//            memberService.tutorJoin(tutorDTO, profileImage, certificationFile);
//            return ResponseEntity.ok(Map.of("message", "튜터 회원가입이 최종 완료되었습니다."));
//        } catch (IllegalArgumentException e) {
//            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
//            // ✅ 따라서 IOException을 여기서 catch하여 처리해야 합니다.
//        } catch (IOException e) {
//            log.error("튜터 회원가입 중 파일 업로드 오류 발생", e);
//            return ResponseEntity.internalServerError().body(Map.of("error", "파일 업로드 중 오류가 발생했습니다."));
//        }
//    }

    @GetMapping(PathConstants.MY_PAGE)
    public String mypage(Model model, Authentication authentication) {
        AuthenticatedUser authUser = (AuthenticatedUser) authentication.getPrincipal();
        String userId = authUser.getId();
        String userRole = authUser.getUserRole();


        // 1. 현재 사용자 정보 조회
        UserProfileDTO userProfile = memberService.getUserProfile(userId);
        model.addAttribute("userProfile", userProfile);

        // 2. 검색 설정을 위한 전체 코드 목록 조회
        Map<String, List<CodeDTO>> codes = searchService.getAllCodes();
        model.addAttribute("codes", codes);

        // 3. 현재 사용자가 설정한 Info 정보 조회
        List<InfoDTO> myInfos = searchService.getMyInfos(userId);
        model.addAttribute("myInfos", myInfos);

        // 4. Stripe에서 결제/수익 정보 조회하여 모델에 추가
        if ("student".equals(userRole) || "tutor".equals(userRole)) {
            PaymentSummaryDTO summary = stripeService.getPaymentSummary(userId, userRole);
            model.addAttribute("paymentSummary", summary);
        }

        return "mypage"; // mypage.html 반환
    }

    // 공통 정보 수정 API
    @PostMapping(PathConstants.USER_EDIT)
    public ResponseEntity<?> updateUser(@RequestBody UserDTO userDTO) {
        memberService.updateUser(userDTO);
        return ResponseEntity.ok(Map.of("message", "공통 정보가 수정되었습니다."));
    }

    // 학생 정보 수정
    @PostMapping(PathConstants.STUDENT_EDIT)
    public ResponseEntity<?> updateStudent(@RequestBody StudentDTO studentDTO) {
        memberService.updateStudent(studentDTO);
        return ResponseEntity.ok(Map.of("message", "학생 정보가 수정되었습니다."));
    }

    /**
     * 튜터 정보 수정을 요청받는 메소드
     */
    @PostMapping(PathConstants.TUTOR_EDIT)
    public ResponseEntity<?> updateTutor(
            @ModelAttribute TutorUpdateFormDTO form,
            @RequestParam(value = "profileImage", required = false) MultipartFile profileImage,
            @RequestParam(value = "certificationFile", required = false) MultipartFile certificationFile) {
        try {
            // 이 서비스 메소드는 파일을 다루므로 IOException을 던질 수 있습니다.
            memberService.requestTutorUpdate(form, profileImage, certificationFile);
            return ResponseEntity.ok(Map.of("message", "튜터 정보 수정 요청이 완료되었습니다. 관리자 승인 후 최종 반영됩니다."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
            // ✅ 따라서 IOException을 여기서 catch하여 처리해야 합니다.
        } catch (IOException e) {
            log.error("튜터 정보 수정 중 파일 처리 오류 발생", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "파일 처리 중 오류가 발생했습니다."));
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    // 회원 탈퇴 페이지
    @GetMapping(PathConstants.USER_LEAVE)
    public String deleteUserPage() {
        // 현재 사용자의 인증 정보를 가져옴
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // 사용자가 익명이거나(로그인 안됨) 인증되지 않은 경우 로그인 페이지로 리다이렉트
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return "redirect:/login";
        }
        return "leave";
    }

    // 회원 탈퇴
    @DeleteMapping(PathConstants.USER_LEAVE + "/{userId}")
    public ResponseEntity<?> deleteUser(@PathVariable("userId") String userId) {
        try {
            memberService.deleteUser(userId);
            return ResponseEntity.ok(Map.of("message", "회원 탈퇴 처리가 완료되었습니다."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
