package com.iams.service;

import com.iams.domain.*;
import com.iams.repo.AuditPlanRepository;
import com.iams.repo.CorrectiveActionRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Figures for the landing dashboard. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    static final Set<CarStatus> OPEN = EnumSet.of(CarStatus.RAISED, CarStatus.RESPONSE_SUBMITTED,
            CarStatus.ACTION_IN_PROGRESS, CarStatus.EVIDENCE_SUBMITTED);

    private final CorrectiveActionRepository cars;
    private final AuditPlanRepository plans;
    private final ReportService reports;

    public DashboardService(CorrectiveActionRepository cars, AuditPlanRepository plans, ReportService reports) {
        this.cars = cars;
        this.plans = plans;
        this.reports = reports;
    }

    /** A chart: rows of label + count, with the largest value for scaling bars. */
    public record Bars(List<CountRow> rows, long max) {
        static Bars of(List<CountRow> rows) {
            return new Bars(rows, rows.stream().mapToLong(CountRow::count).max().orElse(0));
        }
        public boolean isEmpty() { return rows.stream().allMatch(r -> r.count() == 0); }
    }

    public record CycleProgress(String code, long done, long total, Long compliancePercent) {
        public long percent() { return total == 0 ? 0 : Math.round(done * 100.0 / total); }
    }

    public record OrgView(long openNcs, long overdueNcs, long awaitingResponse, long awaitingAuditor,
                          long closedThisYear, Long avgDaysToClose, CycleProgress cycle,
                          Bars byStatus, Bars byDepartment, Bars ageing,
                          List<ReportService.ComplianceRate> complianceTrend,
                          List<CorrectiveAction> overdueList) {}

    public OrgView orgView() {
        LocalDate today = LocalDate.now();
        List<CorrectiveAction> open = cars.findByStatusInOrderByCarNoDesc(OPEN);
        List<CorrectiveAction> overdue = open.stream().filter(CorrectiveAction::isOverdue)
                .sorted((a, b) -> a.getCurrentDue().compareTo(b.getCurrentDue())).toList();
        long awaitingResponse = open.stream().filter(c -> c.getStatus() == CarStatus.RAISED).count();
        long awaitingAuditor = open.stream().filter(c -> c.getStatus() == CarStatus.RESPONSE_SUBMITTED
                || c.getStatus() == CarStatus.EVIDENCE_SUBMITTED).count();

        List<CorrectiveAction> closedThisYear = cars.findByStatusInOrderByCarNoDesc(EnumSet.of(CarStatus.CLOSED)).stream()
                .filter(c -> c.getClosedDate() != null && c.getClosedDate().getYear() == today.getYear()).toList();
        java.util.OptionalDouble avg = closedThisYear.stream().filter(c -> c.getRaisedDate() != null)
                .mapToLong(c -> ChronoUnit.DAYS.between(c.getRaisedDate(), c.getClosedDate())).average();
        Long avgDays = avg.isPresent() ? Long.valueOf(Math.round(avg.getAsDouble())) : null;

        // NCs by status, in life-cycle order.
        Map<CarStatus, Long> counts = new EnumMap<>(CarStatus.class);
        for (Object[] row : cars.countByStatus()) counts.put((CarStatus) row[0], ((Number) row[1]).longValue());
        List<CountRow> byStatus = new ArrayList<>();
        for (CarStatus s : List.of(CarStatus.RAISED, CarStatus.RESPONSE_SUBMITTED, CarStatus.ACTION_IN_PROGRESS,
                CarStatus.EVIDENCE_SUBMITTED, CarStatus.CLOSED)) {
            byStatus.add(new CountRow(s.getLabel(), counts.getOrDefault(s, 0L)));
        }

        List<CountRow> byDept = cars.countByDepartment(OPEN);
        if (byDept.size() > 8) byDept = byDept.subList(0, 8);

        // How long open NCs have been open.
        Map<String, Long> buckets = new LinkedHashMap<>();
        buckets.put("Up to 30 days", 0L);
        buckets.put("31 to 60 days", 0L);
        buckets.put("61 to 90 days", 0L);
        buckets.put("Over 90 days", 0L);
        for (CorrectiveAction c : open) {
            long age = c.getRaisedDate() == null ? 0 : ChronoUnit.DAYS.between(c.getRaisedDate(), today);
            String key = age <= 30 ? "Up to 30 days" : age <= 60 ? "31 to 60 days" : age <= 90 ? "61 to 90 days" : "Over 90 days";
            buckets.merge(key, 1L, Long::sum);
        }
        List<CountRow> ageing = buckets.entrySet().stream().map(e -> new CountRow(e.getKey(), e.getValue())).toList();

        List<ReportService.ComplianceRate> trend = reports.complianceByCycle();
        if (trend.size() > 6) trend = trend.subList(trend.size() - 6, trend.size());

        return new OrgView(open.size(), overdue.size(), awaitingResponse, awaitingAuditor, closedThisYear.size(), avgDays,
                currentCycle(trend), Bars.of(byStatus), Bars.of(byDept), Bars.of(ageing), trend,
                overdue.size() > 8 ? overdue.subList(0, 8) : overdue);
    }

    /** The cycle whose audits started most recently (on or before today). */
    private CycleProgress currentCycle(List<ReportService.ComplianceRate> trend) {
        LocalDate today = LocalDate.now();
        Map<Long, List<AuditPlan>> byCycle = new LinkedHashMap<>();
        for (AuditPlan p : plans.findAll()) byCycle.computeIfAbsent(p.getCycle().getId(), k -> new ArrayList<>()).add(p);
        List<AuditPlan> best = null;
        LocalDate bestStart = null;
        for (List<AuditPlan> ps : byCycle.values()) {
            LocalDate start = ps.stream().map(AuditPlan::getPlannedDate).min(LocalDate::compareTo).orElse(null);
            if (start != null && !start.isAfter(today) && (bestStart == null || start.isAfter(bestStart))) {
                best = ps;
                bestStart = start;
            }
        }
        if (best == null) return null;
        String code = best.get(0).getCycle().getCode();
        long total = best.stream().filter(p -> p.getExecuteStatus() != ExecuteStatus.CANCELLED).count();
        long done = best.stream().filter(p -> p.getExecuteStatus() == ExecuteStatus.COMPLETED
                || p.getExecuteStatus() == ExecuteStatus.COMPLETED_BY_AUDITOR).count();
        Long compliance = trend.stream().filter(t -> t.cycle().equals(code)).findFirst()
                .map(ReportService.ComplianceRate::compliantPercent).orElse(null);
        return new CycleProgress(code, done, total, compliance);
    }

    public List<AuditPlan> upcomingAudits(int days) {
        LocalDate today = LocalDate.now();
        return plans.findByPlannedDateBetweenAndExecuteStatusOrderByPlannedDate(today, today.plusDays(days), ExecuteStatus.PLANNED);
    }
}
