package com.arogyadesk.service;

import com.arogyadesk.dto.DashboardDtos;
import com.arogyadesk.entity.enums.AppointmentStatus;
import com.arogyadesk.entity.enums.ReviewStatus;
import com.arogyadesk.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class DashboardService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalReportRepository reportRepository;
    private final AiAnalysisRepository aiAnalysisRepository;
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final MedicalReportService medicalReportService;

    public DashboardService(
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            MedicalReportRepository reportRepository,
            AiAnalysisRepository aiAnalysisRepository,
            AppointmentService appointmentService,
            PatientService patientService,
            MedicalReportService medicalReportService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.reportRepository = reportRepository;
        this.aiAnalysisRepository = aiAnalysisRepository;
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.medicalReportService = medicalReportService;
    }

    @Transactional(readOnly = true)
    public DashboardDtos.DoctorDashboardResponse getDoctorDashboard() {
        DashboardDtos.DoctorDashboardResponse dto = new DashboardDtos.DoctorDashboardResponse();
        LocalDate today = LocalDate.now();

        dto.setTotalPatients(patientRepository.count());
        dto.setTodaysAppointments(appointmentRepository.countByAppointmentDate(today));
        dto.setPendingAppointments(appointmentRepository.countByStatus(AppointmentStatus.PENDING));
        dto.setCompletedAppointments(appointmentRepository.countByStatus(AppointmentStatus.COMPLETED));
        dto.setUploadedMedicalReports(reportRepository.count());
        dto.setAiAnalysesGenerated(aiAnalysisRepository.count());
        dto.setReportsAwaitingDoctorReview(aiAnalysisRepository.countByReviewStatus(ReviewStatus.PENDING_REVIEW));

        dto.setTodaysAppointmentList(
                appointmentRepository.findByAppointmentDateOrderByAppointmentTimeAsc(today)
                        .stream().map(appointmentService::toResponse).toList());
        dto.setRecentPatients(
                patientRepository.findTop10ByOrderByCreatedAtDesc()
                        .stream().map(patientService::toResponse).toList());
        dto.setRecentReports(
                reportRepository.findTop10ByOrderByUploadedAtDesc()
                        .stream().map(medicalReportService::toReportResponse).toList());
        dto.setRecentAnalyses(
                aiAnalysisRepository.findTop10ByOrderByCreatedAtDesc()
                        .stream().map(medicalReportService::toAnalysisResponse).toList());
        dto.setPendingReviews(
                aiAnalysisRepository.findByReviewStatusOrderByCreatedAtDesc(ReviewStatus.PENDING_REVIEW)
                        .stream().map(medicalReportService::toAnalysisResponse).toList());
        return dto;
    }
}
