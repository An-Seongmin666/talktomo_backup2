package net.datasa.b1102.talktomo.domain.dto;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LessonDTO {
    private Integer id; // schedule 테이블의 고유 ID
    private String lessonTime;
    private String status;
    private LessonStudentDTO student;
    private LessonTutorDTO tutor;
    private String message;
    private String memoStudent;
    private String memoTutor;
}