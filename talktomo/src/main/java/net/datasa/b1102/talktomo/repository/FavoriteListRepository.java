package net.datasa.b1102.talktomo.repository;

import net.datasa.b1102.talktomo.domain.entity.FavoriteListEntity;
import net.datasa.b1102.talktomo.domain.entity.FavoriteListID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface FavoriteListRepository extends JpaRepository<FavoriteListEntity, FavoriteListID> {
    // [수정] List<FavoriteListEntity> -> Page<FavoriteListEntity> 로 반환 타입 변경 및 Pageable 파라미터 추가
    Page<FavoriteListEntity> findByStudent_UserId(String studentId, Pageable pageable);

    List<FavoriteListEntity> findByStudent_UserId(String studentId);

    /**
     * studentId를 기준으로 모든 관심 튜터 데이터를 삭제합니다. (사용자가 학생일 때)
     * @param studentId 학생 ID
     */
    @Transactional
    void deleteByFavoriteListID_StudentId(String studentId);

    /**
     * favoriteTutorId를 기준으로 모든 관심 튜터 데이터를 삭제합니다. (사용자가 튜터일 때)
     * @param favoriteTutorId 튜터 ID
     */
    @Transactional
    void deleteByFavoriteListID_FavoriteTutorId(String favoriteTutorId);
}
