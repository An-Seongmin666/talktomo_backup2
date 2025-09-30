package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.ReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<ReviewEntity, Integer> {
    @Query("SELECT AVG(r.tutorRating) FROM ReviewEntity r WHERE r.tutor.userId = :tutorId")
    Double findAverageRatingByTutorId(@Param("tutorId") String tutorId);

    /**
     * ✅ [수정] 튜터 프로필에 표시할 '학생이 작성한' 리뷰만 조회합니다.
     * 코멘트가 비어있지 않은 리뷰만 가져옵니다.
     */
    @Query("SELECT r FROM ReviewEntity r WHERE r.tutor.userId = :tutorId AND r.tutorRating IS NOT NULL ORDER BY r.slotId DESC")
    List<ReviewEntity> findStudentReviewsForTutor(@Param("tutorId") String tutorId);

    /**
     * 특정 튜터의 모든 평점을 조회하여 평균을 계산합니다.
     * @param tutorId 튜터의 ID
     * @return 평균 평점 (Double)
     */
    @Query("SELECT AVG(r.tutorRating) FROM ReviewEntity r WHERE r.tutor.userId = :tutorId AND r.tutorRating > 0")
    Optional<Double> calculateAverageTutorRating(@Param("tutorId") String tutorId);

    /**
     * 특정 학생의 모든 평점을 조회하여 평균을 계산합니다.
     * @param studentId 학생의 ID
     * @return 평균 평점 (Double)
     */
    @Query("SELECT AVG(r.studentRating) FROM ReviewEntity r WHERE r.student.userId = :studentId AND r.studentRating > 0")
    Optional<Double> calculateAverageStudentRating(@Param("studentId") String studentId);

    // tutorId로 모든 리뷰 데이터 삭제
    @Transactional
    void deleteByTutor_UserId(String tutorId);

    // 아래 메소드를 Repository 인터페이스 안에 추가하세요.
    @Query("SELECT count(r) FROM ReviewEntity r WHERE r.tutor.userId = :tutorId AND r.tutorRating IS NOT NULL")
    long countByTutorWithRating(@Param("tutorId") String tutorId);
}
