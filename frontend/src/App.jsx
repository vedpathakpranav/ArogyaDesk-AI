import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import LoginPage from './pages/LoginPage';
import DoctorDashboardPage from './pages/DoctorDashboardPage';
import DoctorReviewsPage from './pages/DoctorReviewsPage';
import ReceptionistDashboardPage from './pages/ReceptionistDashboardPage';
import PatientDashboardPage from './pages/PatientDashboardPage';
import ReportAnalysisPage from './pages/ReportAnalysisPage';
import ChatbotPage from './pages/ChatbotPage';
import HealthTrendsPage from './pages/HealthTrendsPage';
import PdfReportsPage from './pages/PdfReportsPage';
import AppointmentsPage from './pages/AppointmentsPage';
import PatientsPage from './pages/PatientsPage';

function RootRedirect() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (user.role === 'DOCTOR') return <Navigate to="/doctor" replace />;
  if (user.role === 'RECEPTIONIST') return <Navigate to="/receptionist" replace />;
  return <Navigate to="/patient" replace />;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<RootRedirect />} />

          {/* Doctor Routes */}
          <Route
            path="/doctor"
            element={
              <ProtectedRoute allowedRoles={['DOCTOR']}>
                <DoctorDashboardPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/doctor/reports"
            element={
              <ProtectedRoute allowedRoles={['DOCTOR']}>
                <DoctorReviewsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/doctor/appointments"
            element={
              <ProtectedRoute allowedRoles={['DOCTOR']}>
                <AppointmentsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/doctor/patients"
            element={
              <ProtectedRoute allowedRoles={['DOCTOR']}>
                <PatientsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/doctor/pdfs"
            element={
              <ProtectedRoute allowedRoles={['DOCTOR']}>
                <PdfReportsPage />
              </ProtectedRoute>
            }
          />

          {/* Receptionist Routes */}
          <Route
            path="/receptionist"
            element={
              <ProtectedRoute allowedRoles={['RECEPTIONIST']}>
                <ReceptionistDashboardPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/receptionist/patients"
            element={
              <ProtectedRoute allowedRoles={['RECEPTIONIST']}>
                <PatientsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/receptionist/appointments"
            element={
              <ProtectedRoute allowedRoles={['RECEPTIONIST']}>
                <AppointmentsPage />
              </ProtectedRoute>
            }
          />

          {/* Patient Routes */}
          <Route
            path="/patient"
            element={
              <ProtectedRoute allowedRoles={['PATIENT']}>
                <PatientDashboardPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/patient/reports"
            element={
              <ProtectedRoute allowedRoles={['PATIENT']}>
                <ReportAnalysisPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/patient/assistant"
            element={
              <ProtectedRoute allowedRoles={['PATIENT']}>
                <ChatbotPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/patient/trends"
            element={
              <ProtectedRoute allowedRoles={['PATIENT']}>
                <HealthTrendsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/patient/pdfs"
            element={
              <ProtectedRoute allowedRoles={['PATIENT']}>
                <PdfReportsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/patient/appointments"
            element={
              <ProtectedRoute allowedRoles={['PATIENT']}>
                <AppointmentsPage />
              </ProtectedRoute>
            }
          />

          <Route path="*" element={<RootRedirect />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
