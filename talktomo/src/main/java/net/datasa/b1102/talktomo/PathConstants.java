package net.datasa.b1102.talktomo;

/**
 * 현재 프로젝트의 모든 요청 경로 정의
 */
public interface PathConstants {
    //최상위 경로
    String BASE = "/";
    //테스트 페이지 경로
    String TEST = BASE + "test";

    //회원가입 페이지 경로
    String JOIN = BASE + "join";
    //공통 회원 가입
    String COMMON_JOIN = JOIN + "/common";
    //학생 회원 가입
    String STUDENT_JOIN = JOIN + "/student";
    //튜터 회원 가입
    String TUTOR_JOIN = JOIN + "/tutor";

    //마이페이지
    String MY_PAGE = BASE + "mypage";
    //공통 정보 수정
    String USER_EDIT = MY_PAGE + "/user";
    //학생 정보 수정
    String STUDENT_EDIT = MY_PAGE + "/student";
    //튜터 정보 수정
    String TUTOR_EDIT = MY_PAGE + "/tutor";
    //회원 탈퇴
    String USER_LEAVE = BASE + "leave";

    //리스트 관련 경로
    String LIST = BASE + "list";
    //관심 튜터 등록, 취소
    String FAVOR_LIST = LIST + "/favorite";
    //블랙 학생 등록, 취소
    String BLACK_LIST = LIST + "/black";

    //검색 관련 경로
    String SEARCH = BASE + "search";
    //검색 정보
    String SEARCH_INFO = SEARCH + "/info";
    // 튜터 검색 페이지
    String TUTOR_SEARCH = SEARCH + "/tutor";

    //로그인
    String LOG_IN = BASE + "login";
    //로그아웃
    String LOG_OUT = BASE + "logout";

    // 임시 경로
    String STUDENTMAIN = BASE + "studentmain";

    //쪽지 기능 기본 경로
    String MAIL_BASE = BASE + "mail";
    //쪽지 상세 보기
    String MAIL_VIEW = "/view/{mailId}";
    //새 쪽지 작성
    String MAIL_COMPOSE = "/compose";
    //쪽지 전송 처리
    String MAIL_SEND = "/send";

    //리뷰 기능 기본 경로
    String REVIEW_BASE = BASE + "review";
    //리뷰 작성 페이지
    String REVIEW_WRITE = "/write/{slotId}";
    //학생 리뷰 제출
    String REVIEW_SUBMIT_STUDENT = "/submit/student";
    //튜터 피드백 제출
    String REVIEW_SUBMIT_TUTOR = "/submit/tutor";
    //리뷰 수정 페이지
    String REVIEW_EDIT = "/edit/{slotId}";
    //리뷰 삭제 처리
    String REVIEW_DELETE = "/delete/{slotId}";

    // ✅ [신규] 알람 기능 관련 경로
    String ALARMS = BASE + "alarms";                   // 알람 기록 페이지
    String ALARMS_UNREAD = ALARMS + "/unread";         // 부재중 알람 조회
    String SUBSCRIBE = BASE + "subscribe";             // 실시간 알람 구독
    String ALARM_READ_REDIRECT = ALARMS + "/read/{alarmId}"; // ✅ [신규] 알람 읽음 처리 및 리디렉션 경로

    // ✅ [신규] 관리자 기능 관련 경로
    String ADMIN_BASE = BASE + "admin";
    String ADMIN_TUTOR_APPS = ADMIN_BASE + "/tutor-applications";
    String ADMIN_TUTOR_APP_APPROVE = ADMIN_TUTOR_APPS + "/{tutorId}/approve";
    String ADMIN_TUTOR_APP_REJECT = ADMIN_TUTOR_APPS + "/{tutorId}/reject";

    // 화상채팅 경로
    String RTC_CHAT = "/rtcChat";
}