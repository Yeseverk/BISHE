import { lazy, Suspense } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import Header from './components/layout/Header';
import Footer from './components/layout/Footer';
import ScrollToTop from './components/layout/ScrollToTop';
import TrafficTracker from './components/layout/TrafficTracker';
import ConversionDock from './components/layout/ConversionDock';

const HomePage = lazy(() => import('./pages/HomePage'));
const ProjectListPage = lazy(() => import('./pages/CasePage'));
const ProjectDetailPage = lazy(() => import('./pages/CaseDetailPage'));
const CartPage = lazy(() => import('./pages/CartPage'));
const CustomPage = lazy(() => import('./pages/ConfigPage'));
const AccountPage = lazy(() => import('./pages/AccountPage'));
const OrderPage = lazy(() => import('./pages/OrderPage'));
const PaymentPage = lazy(() => import('./pages/PaymentPage'));
const NotFoundPage = lazy(() => import('./pages/NotFoundPage'));

function Fallback() {
  return (
    <div className="flex min-h-[55vh] items-center justify-center">
      <div className="h-10 w-10 animate-spin rounded-full border-2 border-white/15 border-t-white" />
    </div>
  );
}

export default function App() {
  return (
    <div className="page-shell flex min-h-screen flex-col bg-[var(--page-bg)] text-[var(--ink)]">
      <ScrollToTop />
      <TrafficTracker />
      <Header />
      <main className="flex-1">
        <Suspense fallback={<Fallback />}>
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/projects" element={<ProjectListPage />} />
            <Route path="/projects/:id" element={<ProjectDetailPage />} />
            <Route path="/cases" element={<Navigate to="/projects" replace />} />
            <Route path="/cases/:id" element={<Navigate to="/projects" replace />} />
            <Route path="/cart" element={<CartPage />} />
            <Route path="/custom" element={<CustomPage />} />
            <Route path="/config" element={<Navigate to="/custom" replace />} />
            <Route path="/account" element={<AccountPage />} />
            <Route path="/orders" element={<OrderPage />} />
            <Route path="/payment" element={<PaymentPage />} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </Suspense>
      </main>
      <ConversionDock />
      <Footer />
    </div>
  );
}
