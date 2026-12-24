package com.arogyadesk.service;

import com.arogyadesk.dto.TrendDtos;
import com.arogyadesk.entity.ExtractedReportData;
import com.arogyadesk.entity.HealthTrend;
import com.arogyadesk.entity.Patient;
import com.arogyadesk.repository.ExtractedReportDataRepository;
import com.arogyadesk.repository.HealthTrendRepository;
import com.arogyadesk.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
public class HealthTrendService {

    private final ExtractedReportDataRepository extractedDataRepository;
    private final HealthTrendRepository healthTrendRepository;
    private final PatientRepository patientRepository;
    private final AuthService authService;

    public HealthTrendService(
            ExtractedReportDataRepository extractedDataRepository,
            HealthTrendRepository healthTrendRepository,
            PatientRepository patientRepository,
            AuthService authService) {
        this.extractedDataRepository = extractedDataRepository;
        this.healthTrendRepository = healthTrendRepository;
        this.patientRepository = patientRepository;
        this.authService = authService;
    }

    @Transactional
    public void recomputeTrendsForPatient(Long patientId) {
        Patient patient = patientRepository.findById(patientId).orElse(null);
        if (patient == null) {
            return;
        }

        List<ExtractedReportData> allTests = extractedDataRepository
                .findByPatientIdOrderByTestDateAscCreatedAtAsc(patientId);

        // Group strictly by normalized test name + normalized unit so only comparable measurements are compared
        Map<String, List<ExtractedReportData>> grouped = new LinkedHashMap<>();
        for (ExtractedReportData item : allTests) {
            if (item.getNumericValue() == null) {
                continue;
            }
            String normName = (item.getNormalizedTestName() != null && !item.getNormalizedTestName().isBlank())
                    ? item.getNormalizedTestName().trim().toLowerCase()
                    : item.getTestName().trim().toLowerCase();
            String unit = item.getUnit() != null ? item.getUnit().trim().toLowerCase() : "";
            String key = normName + "||" + unit;
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
        }

        healthTrendRepository.deleteByPatientId(patientId);
        healthTrendRepository.flush();

        for (List<ExtractedReportData> series : grouped.values()) {
            if (series.size() < 2) {
                continue;
            }
            series.sort(Comparator
                    .comparing((ExtractedReportData e) -> effectiveDate(e))
                    .thenComparing(ExtractedReportData::getCreatedAt));

            ExtractedReportData prev = series.get(series.size() - 2);
            ExtractedReportData latest = series.get(series.size() - 1);

            double diff = round2(latest.getNumericValue() - prev.getNumericValue());
            String direction;
            if (Math.abs(diff) < 0.001) {
                direction = "UNCHANGED";
            } else if (diff > 0) {
                direction = "INCREASED";
            } else {
                direction = "DECREASED";
            }

            String displayName = (latest.getNormalizedTestName() != null && !latest.getNormalizedTestName().isBlank())
                    ? latest.getNormalizedTestName()
                    : latest.getTestName();
            String unitStr = latest.getUnit() != null ? latest.getUnit() : "";
            String refRange = latest.getReferenceRange() != null ? latest.getReferenceRange() : "Not provided";

            HealthTrend trend = new HealthTrend();
            trend.setPatient(patient);
            trend.setTestName(displayName);
            trend.setPreviousValue(round2(prev.getNumericValue()));
            trend.setLatestValue(round2(latest.getNumericValue()));
            trend.setUnit(unitStr);
            trend.setDifferenceValue(diff);
            trend.setChangeDirection(direction);
            trend.setReferenceRange(refRange);
            trend.setPreviousDate(effectiveDate(prev));
            trend.setLatestDate(effectiveDate(latest));
            trend.setExplanation(buildCautiousExplanation(displayName, prev.getNumericValue(), latest.getNumericValue(), diff, direction, unitStr, refRange));

            healthTrendRepository.save(trend);
        }
    }

    @Transactional(readOnly = true)
    public List<TrendDtos.HealthTrendResponse> getTrendsForPatient(Long patientId) {
        authService.verifyPatientMedicalAccess(patientId);

        List<HealthTrend> savedTrends = healthTrendRepository.findByPatientIdOrderByLatestDateDescIdDesc(patientId);
        List<ExtractedReportData> allTests = extractedDataRepository
                .findByPatientIdOrderByTestDateAscCreatedAtAsc(patientId);

        Map<String, List<TrendDtos.HealthTrendHistoryPoint>> historyMap = new LinkedHashMap<>();
        for (ExtractedReportData item : allTests) {
            if (item.getNumericValue() == null) {
                continue;
            }
            String normName = (item.getNormalizedTestName() != null && !item.getNormalizedTestName().isBlank())
                    ? item.getNormalizedTestName().trim().toLowerCase()
                    : item.getTestName().trim().toLowerCase();
            String unit = item.getUnit() != null ? item.getUnit().trim().toLowerCase() : "";
            String key = normName + "||" + unit;

            TrendDtos.HealthTrendHistoryPoint pt = new TrendDtos.HealthTrendHistoryPoint();
            pt.setDateLabel(effectiveDate(item).toString());
            pt.setValue(round2(item.getNumericValue()));
            pt.setUnit(item.getUnit());
            pt.setStatus(item.getStatus() != null ? item.getStatus().name() : "NORMAL");
            historyMap.computeIfAbsent(key, k -> new ArrayList<>()).add(pt);
        }

        List<TrendDtos.HealthTrendResponse> result = new ArrayList<>();
        for (HealthTrend t : savedTrends) {
            TrendDtos.HealthTrendResponse dto = new TrendDtos.HealthTrendResponse();
            dto.setId(t.getId());
            dto.setTestName(t.getTestName());
            dto.setPreviousValue(t.getPreviousValue());
            dto.setLatestValue(t.getLatestValue());
            dto.setUnit(t.getUnit());
            dto.setDifferenceValue(t.getDifferenceValue());
            dto.setChangeDirection(t.getChangeDirection());
            dto.setReferenceRange(t.getReferenceRange());
            dto.setPreviousDate(t.getPreviousDate());
            dto.setLatestDate(t.getLatestDate());
            dto.setExplanation(t.getExplanation());

            String key = t.getTestName().trim().toLowerCase() + "||" + (t.getUnit() != null ? t.getUnit().trim().toLowerCase() : "");
            dto.setHistory(historyMap.getOrDefault(key, List.of()));
            result.add(dto);
        }
        return result;
    }

    private LocalDate effectiveDate(ExtractedReportData item) {
        if (item.getTestDate() != null) {
            return item.getTestDate();
        }
        if (item.getReport() != null && item.getReport().getReportDate() != null) {
            return item.getReport().getReportDate();
        }
        return item.getCreatedAt() != null ? item.getCreatedAt().toLocalDate() : LocalDate.now();
    }

    private String buildCautiousExplanation(
            String testName,
            double prev,
            double latest,
            double diff,
            String direction,
            String unit,
            String refRange) {
        String unitPart = unit.isBlank() ? "" : " " + unit;
        if ("UNCHANGED".equals(direction)) {
            return String.format("%s remained unchanged at %.2f%s (Reference range: %s). Please review with Dr. Alisha for clinical context.",
                    testName, latest, unitPart, refRange);
        }
        return String.format("%s %s from %.2f%s to %.2f%s (numerical difference: %+.2f%s; printed reference range: %s). Numerical shifts alone do not confirm clinical improvement or worsening; Dr. Alisha can interpret this trend alongside your overall health.",
                testName,
                direction.toLowerCase(),
                prev, unitPart,
                latest, unitPart,
                diff, unitPart,
                refRange);
    }

    private double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
