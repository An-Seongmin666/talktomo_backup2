package net.datasa.b1102.talktomo.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.SearchCriteriaDTO;
import net.datasa.b1102.talktomo.domain.entity.*;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class TutorRepositoryImpl implements TutorRepositoryCustom {

    @PersistenceContext
    private final EntityManager em;

    @Override
    public List<Tuple> searchByCriteria(SearchCriteriaDTO criteria, String sort) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> cq = cb.createTupleQuery();
        Root<TutorEntity> tutor = cq.from(TutorEntity.class);
        Join<TutorEntity, UserEntity> user = tutor.join("user");
        Join<UserEntity, ReviewEntity> review = user.join("reviews", JoinType.LEFT);

        Expression<Double> avgRating = cb.avg(review.get("tutorRating"));

        List<Predicate> predicates = new ArrayList<>();
        // ... (기존 predicates 추가 로직은 모두 동일하게 유지) ...
        predicates.add(cb.equal(user.get("state"), "active"));
        predicates.add(cb.equal(tutor.get("approval"), "normal"));
        if (StringUtils.hasText(criteria.getLanguage())) {
            predicates.add(cb.equal(tutor.get("language"), criteria.getLanguage()));
        }
        predicates.add(cb.equal(tutor.get("languageAvailable"), criteria.isLanguageOther()));
        if (criteria.getGoals() != null && !criteria.getGoals().isEmpty()) {
            predicates.add(createExistsSubquery(cb, cq, tutor, "goal", criteria.getGoals()));
        }
        if (criteria.getSubjects() != null && !criteria.getSubjects().isEmpty()) {
            predicates.add(createExistsSubquery(cb, cq, tutor, "subject", criteria.getSubjects()));
        }
        if (criteria.getLevels() != null && !criteria.getLevels().isEmpty()) {
            predicates.add(createExistsSubquery(cb, cq, tutor, "level", criteria.getLevels()));
        }
        if (criteria.getBudgetBottom() != null && criteria.getBudgetTop() != null) {
            predicates.add(cb.between(tutor.get("budget"), criteria.getBudgetBottom(), criteria.getBudgetTop()));
        }
        boolean hasDateFilter = StringUtils.hasText(criteria.getStartDate()) && StringUtils.hasText(criteria.getEndDate());
        boolean hasDayFilter = criteria.getDays() != null && !criteria.getDays().isEmpty();

        if (hasDateFilter || hasDayFilter) {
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
            predicates.add(createScheduleExistsSubquery(cb, cq, tutor, criteria));
        }


        // [핵심 수정] multiselect와 groupBy를 명시적으로 작성하고 distinct 제거
        cq.multiselect(
                        tutor.alias("tutor"),
                        avgRating.alias("avgRating")
                ).where(cb.and(predicates.toArray(new Predicate[0])))
                .groupBy(tutor.get("tutorId")); // 그룹화는 tutorId만으로 충분합니다.

        // 동적 정렬 로직
        Order order;
        switch (sort) {
            case "price_desc":
                // 수업료로 정렬할 때는 MAX 또는 MIN을 사용하여 그룹 내의 값을 명확히 지정
                order = cb.desc(cb.max(tutor.get("budget")));
                break;
            case "price_asc":
                order = cb.asc(cb.min(tutor.get("budget")));
                break;
            default: // "rating" 및 기본값
                order = cb.desc(cb.coalesce(avgRating, 0.0));
                break;
        }

        cq.orderBy(order);

        return em.createQuery(cq).getResultList();
    }

    @Override
    public List<Tuple> findRecommendedTutors(String language) {
        // [수정] JOIN FETCH t.user 구문을 추가하여 UserEntity를 즉시 로딩합니다.
        String jpql = "SELECT t as tutor, AVG(r.tutorRating) as avgRating FROM TutorEntity t " +
                "JOIN FETCH t.user " +
                "LEFT JOIN t.user.reviews r " +
                "WHERE t.language = :language AND t.user.state = 'active' AND t.approval = 'normal' " +
                "GROUP BY t.tutorId " +
                "ORDER BY AVG(r.tutorRating) DESC NULLS LAST";

        return em.createQuery(jpql, Tuple.class)
                .setParameter("language", language)
                .setMaxResults(3)
                .getResultList();
    }

    private Predicate createExistsSubquery(CriteriaBuilder cb, CriteriaQuery<?> cq, Root<TutorEntity> tutor, String group, List<String> details) {
        Subquery<Integer> subquery = cq.subquery(Integer.class);
        Root<InfoEntity> info = subquery.from(InfoEntity.class);
        subquery.select(cb.literal(1))
                .where(
                        cb.equal(info.get("user"), tutor.get("user")),
                        cb.equal(info.get("infoID").get("codeGroup"), group),
                        info.get("infoID").get("codeDetail").in(details)
                );
        return cb.exists(subquery);
    }

    private Predicate createScheduleExistsSubquery(CriteriaBuilder cb, CriteriaQuery<?> cq, Root<TutorEntity> tutor, SearchCriteriaDTO criteria) {
        List<Integer> hours = criteria.getHours();
        List<String> days = criteria.getDays();
        String startDate = criteria.getStartDate();
        String endDate = criteria.getEndDate();

        boolean hasTimeFilter = (hours != null && !hours.isEmpty());
        boolean hasDayFilter = (days != null && !days.isEmpty());
        boolean hasDateFilter = (StringUtils.hasText(startDate) && StringUtils.hasText(endDate));

        if (!hasTimeFilter && !hasDayFilter && !hasDateFilter) {
            return cb.conjunction();
        }

        Subquery<Integer> subquery = cq.subquery(Integer.class);
        Root<ScheduleSlotEntity> slot = subquery.from(ScheduleSlotEntity.class);
        List<Predicate> schedulePredicates = new ArrayList<>();

        schedulePredicates.add(cb.equal(slot.get("tutor").get("userId"), tutor.get("tutorId")));
        schedulePredicates.add(cb.equal(slot.get("isAvailable"), 1));

        if (hasDateFilter) {
            LocalDate start = LocalDate.parse(startDate);
            LocalDate end = LocalDate.parse(endDate);
            schedulePredicates.add(cb.between(slot.get("lessonTime"), start.atStartOfDay(), end.plusDays(1).atStartOfDay()));
        }
        if (hasTimeFilter) {
            schedulePredicates.add(cb.function("hour", Integer.class, slot.get("lessonTime")).in(hours));
        }
        if (hasDayFilter) {
            List<Integer> dayOfWeekInts = days.stream()
                    .map(dayCode -> (Integer.parseInt(dayCode.substring(1)) + 6) % 7) // 0(sun)->6, 1(mon)->0 in mysql WEEKDAY()
                    .collect(Collectors.toList());
            if(!dayOfWeekInts.isEmpty()){
                schedulePredicates.add(cb.function("weekday", Integer.class, slot.get("lessonTime")).in(dayOfWeekInts));
            }
        }

        subquery.select(cb.literal(1)).where(schedulePredicates.toArray(new Predicate[0]));
        return cb.exists(subquery);
    }

    // [추가] ID 목록으로 튜터 정보와 평점을 조회하는 메서드 구현
    @Override
    public List<Tuple> findTutorsWithRatingsByIds(List<String> tutorIds) {
        if (tutorIds == null || tutorIds.isEmpty()) {
            return Collections.emptyList();
        }
        String jpql = "SELECT t as tutor, AVG(r.tutorRating) as avgRating FROM TutorEntity t " +
                "JOIN FETCH t.user " +
                "LEFT JOIN t.user.reviews r " +
                "WHERE t.tutorId IN :tutorIds " +
                "GROUP BY t.tutorId, t.user.userId, t.language, t.introduction, t.budget, t.profileThumbFileName ";

        return em.createQuery(jpql, Tuple.class)
                .setParameter("tutorIds", tutorIds)
                .getResultList();
    }
}

