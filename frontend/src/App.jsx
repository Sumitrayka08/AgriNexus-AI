import React, { useState } from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate, Outlet } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { AccessibilityProvider } from './context/AccessibilityContext';
import { ToastProvider } from './context/ToastContext';
import ErrorBoundary from './components/ErrorBoundary';
import Navbar from './components/Navbar';
import Sidebar from './components/Sidebar';
import ProtectedRoute from './components/ProtectedRoute';
import NotFound from './pages/NotFound';

import Login from './pages/auth/Login';
import Register from './pages/auth/Register';

import FarmerDashboard from './pages/farmer/FarmerDashboard';
import FarmerToday from './pages/farmer/FarmerToday';
import FarmerSprayWindow from './pages/farmer/FarmerSprayWindow';
import FarmerVoice from './pages/farmer/FarmerVoice';
import FarmerAlerts from './pages/farmer/FarmerAlerts';
import FarmerSchemes from './pages/farmer/FarmerSchemes';
import FarmerLossReport from './pages/farmer/FarmerLossReport';
import FarmerEquipment from './pages/farmer/FarmerEquipment';
import FarmerProfile from './pages/farmer/FarmerProfile';
import FarmerFarms from './pages/farmer/FarmerFarms';
import FarmerCrops from './pages/farmer/FarmerCrops';
import FarmerSoil from './pages/farmer/FarmerSoil';
import FarmerIrrigation from './pages/farmer/FarmerIrrigation';
import FarmerRecommendation from './pages/farmer/FarmerRecommendation';
import FarmerImageAnalysis from './pages/farmer/FarmerImageAnalysis';
import FarmerHistory from './pages/farmer/FarmerHistory';
import FarmerQueries from './pages/farmer/FarmerQueries';
import FarmerAssistant from './pages/farmer/FarmerAssistant';

import ExpertDashboard from './pages/expert/ExpertDashboard';
import ExpertQueries from './pages/expert/ExpertQueries';
import ExpertQueryDetail from './pages/expert/ExpertQueryDetail';

import AdminDashboard from './pages/admin/AdminDashboard';
import AdminUsers from './pages/admin/AdminUsers';
import AdminKnowledge from './pages/admin/AdminKnowledge';
import AdminAnalytics from './pages/admin/AdminAnalytics';
import AdminModelEvaluation from './pages/admin/AdminModelEvaluation';
import AdminSchemes from './pages/admin/AdminSchemes';
import AdminModeration from './pages/admin/AdminModeration';
import PublicVerifyReport from './pages/public/PublicVerifyReport';

const AppLayout = () => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col font-sans">
      <Navbar
        mobileMenuOpen={mobileMenuOpen}
        onToggleSidebar={() => setMobileMenuOpen((prev) => !prev)}
      />
      <div className="flex-1 flex overflow-x-clip">
        <Sidebar mobileOpen={mobileMenuOpen} onClose={() => setMobileMenuOpen(false)} />
        <main className="flex-1 min-w-0 p-4 sm:p-6 overflow-y-auto max-w-7xl mx-auto w-full">
          <Outlet />
        </main>
      </div>
    </div>
  );
};

const RootRedirect = () => {
  const { user, isAuthenticated, loading } = useAuth();

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-screen bg-slate-950 text-emerald-400">
        <div className="animate-spin rounded-full h-10 w-10 border-2 border-emerald-500 border-t-transparent"></div>
      </div>
    );
  }

  if (!isAuthenticated) return <Navigate to="/login" replace />;

  if (user?.role === 'FARMER') return <Navigate to="/farmer/today" replace />;
  if (user?.role === 'EXPERT') return <Navigate to="/expert/dashboard" replace />;
  if (user?.role === 'ADMIN') return <Navigate to="/admin/dashboard" replace />;

  return <Navigate to="/login" replace />;
};

const App = () => {
  return (
    <ErrorBoundary>
      <ToastProvider>
        <AuthProvider>
          <AccessibilityProvider>
            <Router>
            <Routes>
              {/* Public Auth & Verification Routes */}
              <Route path="/login" element={<Login />} />
              <Route path="/register" element={<Register />} />
              <Route path="/verify" element={<PublicVerifyReport />} />
              <Route path="/verify/:reportId" element={<PublicVerifyReport />} />

              {/* Root Redirect */}
              <Route path="/" element={<RootRedirect />} />

              {/* Farmer Protected Routes */}
              <Route element={<ProtectedRoute allowedRoles={['FARMER']}><AppLayout /></ProtectedRoute>}>
                <Route path="/farmer/today" element={<FarmerToday />} />
                <Route path="/farmer/spray-window" element={<FarmerSprayWindow />} />
                <Route path="/farmer/voice" element={<FarmerVoice />} />
                <Route path="/farmer/alerts" element={<FarmerAlerts />} />
                <Route path="/farmer/schemes" element={<FarmerSchemes />} />
                <Route path="/farmer/loss-report" element={<FarmerLossReport />} />
                <Route path="/farmer/equipment" element={<FarmerEquipment />} />
                <Route path="/farmer/dashboard" element={<FarmerDashboard />} />
                <Route path="/farmer/profile" element={<FarmerProfile />} />
                <Route path="/farmer/farms" element={<FarmerFarms />} />
                <Route path="/farmer/crops" element={<FarmerCrops />} />
                <Route path="/farmer/soil" element={<FarmerSoil />} />
                <Route path="/farmer/irrigation" element={<FarmerIrrigation />} />
                <Route path="/farmer/recommendation" element={<FarmerRecommendation />} />
                <Route path="/farmer/image-analysis" element={<FarmerImageAnalysis />} />
                <Route path="/farmer/history" element={<FarmerHistory />} />
                <Route path="/farmer/queries" element={<FarmerQueries />} />
                <Route path="/farmer/assistant" element={<FarmerAssistant />} />
              </Route>

              {/* Expert Protected Routes */}
              <Route element={<ProtectedRoute allowedRoles={['EXPERT', 'ADMIN']}><AppLayout /></ProtectedRoute>}>
                <Route path="/expert/dashboard" element={<ExpertDashboard />} />
                <Route path="/expert/queries" element={<ExpertQueries />} />
                <Route path="/expert/queries/:id" element={<ExpertQueryDetail />} />
              </Route>

              {/* Admin Protected Routes */}
              <Route element={<ProtectedRoute allowedRoles={['ADMIN']}><AppLayout /></ProtectedRoute>}>
                <Route path="/admin/dashboard" element={<AdminDashboard />} />
                <Route path="/admin/users" element={<AdminUsers />} />
                <Route path="/admin/knowledge" element={<AdminKnowledge />} />
                <Route path="/admin/analytics" element={<AdminAnalytics />} />
                <Route path="/admin/evaluation" element={<AdminModelEvaluation />} />
                <Route path="/admin/schemes" element={<AdminSchemes />} />
                <Route path="/admin/moderation" element={<AdminModeration />} />
              </Route>

              {/* Friendly 404 Catch-All */}
              <Route path="*" element={<NotFound />} />
            </Routes>
          </Router>
          </AccessibilityProvider>
        </AuthProvider>
      </ToastProvider>
    </ErrorBoundary>
  );
};

export default App;
