package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchCriteriaDTO {
    // Top bar
    private String language;
    private boolean languageOther;
    private String startDate;
    private String endDate;

    // Sidebar filters
    private List<String> goals;
    private List<String> subjects;
    private List<String> levels;
    private Integer budgetTop;
    private Integer budgetBottom;
    private String startTime; // Hour (0-23)
    private String endTime;   // Hour (0-23)
    private List<String> days;

    // For backend processing
    private List<Integer> hours;
}