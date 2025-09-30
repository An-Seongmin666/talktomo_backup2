package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.StatisticsDTO;
import net.datasa.b1102.talktomo.service.StatisticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 통계 데이터 제공을 위한 REST 컨트롤러
 */
@RestController
@RequestMapping("/admin/api/statistics") // API 경로는 /api/ 로 명확하게 분리
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /**
     * 대시보드 및 통계 페이지에 필요한 집계 데이터를 반환합니다.
     * @param period 조회 기간 (기본값: "weekly")
     * @return 통계 데이터 DTO
     */
    @GetMapping("/dashboard")
    public ResponseEntity<StatisticsDTO> getDashboardStatistics(
            @RequestParam(name = "period", defaultValue = "weekly") String period) {
        StatisticsDTO stats = statisticsService.getDashboardStatistics(period);
        return ResponseEntity.ok(stats);
    }
}
