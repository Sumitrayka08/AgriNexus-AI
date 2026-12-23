import React, { Suspense, lazy, useEffect, useState } from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate, Outlet } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { AuthProvider, useAuth } from './context/AuthContext';
import { AccessibilityProvider } from './context/AccessibilityContext';
import { ToastProvider } from './context/ToastContext';
import { ThemeProvider } from './context/ThemeContext';
import ErrorBoundary from './components/ErrorBoundary';
import Navbar from './components/Navbar';
import Sidebar from './components/Sidebar';
import BottomTabBar from './components/BottomTabBar';
import Breadcrumbs from './components/Breadcrumbs';
import ProtectedRoute from './components/ProtectedRoute';
import { SkeletonCardGrid } from './components/Skeleton';

import LandingPage from './pages/LandingPage';
import Login from './pages/auth/Login';
import Register from './pages/auth/Register';

const NotFound = lazy(() => import('./pages/NotFound'));
const FarmerDashboard = lazy(() => import('./pages/farmer/FarmerDashboard'));
const FarmerToday = lazy(() => import('./pages/farmer/FarmerToday'));
const FarmerSprayWindow = lazy(() => import('./pages/farmer/FarmerSprayWindow'));
const FarmerVoice = lazy(() => import('./pages/farmer/FarmerVoice'));
const FarmerAlerts = lazy(() => import('./pages/farmer/FarmerAlerts'));
const FarmerSchemes = lazy(() => import('./pages/farmer/FarmerSchemes'));
const FarmerLossReport = lazy(() => import('./pages/farmer/FarmerLossReport'));
const FarmerEquipment = lazy(() => import('./pages/farmer/FarmerEquipment'));
const FarmerProfile = lazy(() => import('./pages/farmer/FarmerProfile'));
const FarmerFarms = lazy(() => import('./pages/farmer/FarmerFarms'));
const FarmerCrops = lazy(() => import('./pages/farmer/FarmerCrops'));
const FarmerSoil = lazy(() => import('./pages/farmer/FarmerSoil'));
const FarmerIrrigation = lazy(() => import('./pages/farmer/FarmerIrrigation'));
const FarmerRecommendation = lazy(() => import('./pages/farmer/FarmerRecommendation'));
const FarmerImageAnalysis = lazy(() => import('./pages/farmer/FarmerImageAnalysis'));
const FarmerHistory = lazy(() => import('./pages/farmer/FarmerHistory'));
const FarmerQueries = lazy(() => import('./pages/farmer/FarmerQueries'));
const FarmerAssistant = lazy(() => import('./pages/farmer/FarmerAssistant'));

const ExpertDashboard = lazy(() => import('./pages/expert/ExpertDashboard'));
const ExpertQueries = lazy(() => import('./pages/expert/ExpertQueries'));
const ExpertQueryDetail = lazy(() => import('./pages/expert/ExpertQueryDetail'));

const AdminDashboard = lazy(() => import('./pages/admin/AdminDashboard'));
const AdminUsers = lazy(() => import('./pages/admin/AdminUsers'));
const AdminKnowledge = lazy(() => import('./pages/admin/AdminKnowledge'));
const AdminAnalytics = lazy(() => import('./pages/admin/AdminAnalytics'));
const AdminModelEvaluation = lazy(() => import('./pages/admin/AdminModelEvaluation'));
const AdminSchemes = lazy(() => import('./pages/admin/AdminSchemes'));
const AdminModeration = lazy(() => import('./pages/admin/AdminModeration'));
const PublicVerifyReport = lazy(() => import('./pages/public/PublicVerifyReport'));

const SwUpdateBanner = () => {
  const { t } = useTranslation();
  const [swUpdater, setSwUpdater] = useState(null);

  useEffect(() => {
    const handler = (e) => {
      setSwUpdater(() => e?.detail?.updateSW || (() => window.location.reload()));
    };
    window.addEventListener('agrinexus-sw-update', handler);
    return () => window.removeEventListener('agrinexus-sw-update', handler);
  }, []);

  if (!swUpdater) return null;

  return (
    <div
      role="status"
      className="bg-emerald-950/95 border-b border-emerald-600/60 px-4 py-2 text-xs text-emerald-100 flex flex-wrap items-center justify-between gap-2"
    >
      <span>{t('pwa.updateAvailable')}</span>
      <button
        type="button"
        onClick={() => swUpdater(true)}
        className="px-3 min-h-9 rounded-lg bg-emerald-500 text-slate-950 font-bold hover:bg-emerald-400"
      >
        {t('pwa.refreshNow')}
      </button>
    </div>
  );
};

const AppLayout = () => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col font-sans">
      <SwUpdateBanner />
      <Navbar
        mobileMenuOpen={mobileMenuOpen}
        onToggleSidebar={() => setMobileMenuOpen((prev) => !prev)}
      />
      <div className="flex-1 flex overflow-x-clip">
        <Sidebar mobileOpen={mobileMenuOpen} onClose={() => setMobileMenuOpen(false)} />
        <main className="flex-1 min-w-0 p-4 sm:p-6 pb-24 md:pb-6 overflow-y-auto max-w-7xl mx-auto w-full page-enter">
          <Breadcrumbs />
          <Suspense fallback={<SkeletonCardGrid count={3} columns="grid-cols-1 md:grid-cols-3" />}>
            <Outlet />
          </Suspense>
        </main>
      </div>
      <BottomTabBar onOpenMore={() => setMobileMenuOpen(true)} />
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

  if (!isAuthenticated) return <LandingPage />;

  if (user?.role === 'FARMER') return <Navigate to="/farmer/today" replace />;
  if (user?.role === 'EXPERT') return <Navigate to="/expert/dashboard" replace />;
  if (user?.role === 'ADMIN') return <Navigate to="/admin/dashboard" replace />;

  return <LandingPage />;
};

const App = () => {
  return (
    <ErrorBoundary>
      <ThemeProvider>
        <ToastProvider>
          <AuthProvider>
            <AccessibilityProvider>
              <Router>
                <Suspense fallback={<div className="p-6 max-w-5xl mx-auto"><SkeletonCardGrid count={3} /></div>}>
                  <Routes>
                    {/* Public Auth & Verification Routes */}
                    <Route path="/login" element={<Login />} />
                    <Route path="/register" element={<Register />} />
                    <Route path="/verify" element={<PublicVerifyReport />} />
                    <Route path="/verify/:reportId" element={<PublicVerifyReport />} />

                    {/* Root Landing or Role Redirect */}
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
                </Suspense>
              </Router>
            </AccessibilityProvider>
          </AuthProvider>
        </ToastProvider>
      </ThemeProvider>
    </ErrorBoundary>
  );
};

export default App;
