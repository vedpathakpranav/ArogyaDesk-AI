package com.arogyadesk.dto;

import java.util.List;

public class DashboardDtos {

    public static class DoctorDashboardResponse {
        private long totalPatients;
        private long todaysAppointments;
        private long pendingAppointments;
        private long completedAppointments;
        private long uploadedMedicalReports;
        private long aiAnalysesGenerated;
        private long reportsAwaitingDoctorReview;
        private List<AppointmentDtos.AppointmentResponse> todaysAppointmentList;
        private List<PatientDtos.PatientResponse> recentPatients;
        private List<ReportDtos.MedicalReportResponse> recentReports;
        private List<ReportDtos.AiAnalysisResponse> recentAnalyses;
        private List<ReportDtos.AiAnalysisResponse> pendingReviews;

        public long getTotalPatients() { return totalPatients; }
        public void setTotalPatients(long totalPatients) { this.totalPatients = totalPatients; }
        public long getTodaysAppointments() { return todaysAppointments; }
        public void setTodaysAppointments(long todaysAppointments) { this.todaysAppointments = todaysAppointments; }
        public long getPendingAppointments() { return pendingAppointments; }
        public void setPendingAppointments(long pendingAppointments) { this.pendingAppointments = pendingAppointments; }
        public long getCompletedAppointments() { return completedAppointments; }
        public void setCompletedAppointments(long completedAppointments) { this.completedAppointments = completedAppointments; }
        public long getUploadedMedicalReports() { return uploadedMedicalReports; }
        public void setUploadedMedicalReports(long uploadedMedicalReports) { this.uploadedMedicalReports = uploadedMedicalReports; }
        public long getAiAnalysesGenerated() { return aiAnalysesGenerated; }
        public void setAiAnalysesGenerated(long aiAnalysesGenerated) { this.aiAnalysesGenerated = aiAnalysesGenerated; }
        public long getReportsAwaitingDoctorReview() { return reportsAwaitingDoctorReview; }
        public void setReportsAwaitingDoctorReview(long reportsAwaitingDoctorReview) { this.reportsAwaitingDoctorReview = reportsAwaitingDoctorReview; }
        public List<AppointmentDtos.AppointmentResponse> getTodaysAppointmentList() { return todaysAppointmentList; }
        public void setTodaysAppointmentList(List<AppointmentDtos.AppointmentResponse> todaysAppointmentList) { this.todaysAppointmentList = todaysAppointmentList; }
        public List<PatientDtos.PatientResponse> getRecentPatients() { return recentPatients; }
        public void setRecentPatients(List<PatientDtos.PatientResponse> recentPatients) { this.recentPatients = recentPatients; }
        public List<ReportDtos.MedicalReportResponse> getRecentReports() { return recentReports; }
        public void setRecentReports(List<ReportDtos.MedicalReportResponse> recentReports) { this.recentReports = recentReports; }
        public List<ReportDtos.AiAnalysisResponse> getRecentAnalyses() { return recentAnalyses; }
        public void setRecentAnalyses(List<ReportDtos.AiAnalysisResponse> recentAnalyses) { this.recentAnalyses = recentAnalyses; }
        public List<ReportDtos.AiAnalysisResponse> getPendingReviews() { return pendingReviews; }
        public void setPendingReviews(List<ReportDtos.AiAnalysisResponse> pendingReviews) { this.pendingReviews = pendingReviews; }
    }
}
