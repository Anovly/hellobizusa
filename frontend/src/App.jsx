import React from 'react';
import { RouterProvider, Routes, useLocation } from './lib/router.jsx';
import { AuthProvider } from './lib/auth.jsx';
import { PlaceProvider } from './lib/place.jsx';
import { StepUpProvider } from './lib/stepup.jsx';
import { BottomNav, Footer, SideNav, TopNav } from './components/Layout.jsx';
import { ChatWidget } from './components/Assistant.jsx';
import { BusinessModalProvider } from './components/BusinessModal.jsx';
import Home from './pages/Home.jsx';
import Directory from './pages/Directory.jsx';
import BusinessPage from './pages/BusinessPage.jsx';
import WebsiteDev from './pages/WebsiteDev.jsx';
import Pricing from './pages/Pricing.jsx';
import Contact from './pages/Contact.jsx';
import ListYourBusiness from './pages/ListYourBusiness.jsx';
import AiPage from './pages/AiPage.jsx';
import { AdminLogin, ForgotPassword, Login, NotFound, Register } from './pages/Auth.jsx';
import Portal from './pages/owner/Portal.jsx';
import Admin from './pages/admin/Admin.jsx';

const ROUTES = [
  ['/', Home],
  ['/directory/:dir?', Directory],
  ['/business/:id', BusinessPage],
  ['/website-development', WebsiteDev],
  ['/pricing', Pricing],
  ['/contact', Contact],
  ['/list-your-business', ListYourBusiness],
  ['/ai', AiPage],
  ['/login', Login],
  ['/register', Register],
  ['/forgot-password', ForgotPassword],
  ['/portal/:section?/:id?', Portal],
  ['/admin/login', AdminLogin],
  ['/admin/:section?/:id?', Admin],
];

function Shell() {
  const { path } = useLocation();
  const admin = path.startsWith('/admin') && path !== '/admin/login';
  return (
    <>
      <a href="#main" className="visually-hidden-focusable btn btn-sun position-absolute m-2" style={{ zIndex: 2000 }}>Skip to content</a>
      <TopNav />
      <div className="layout">
        {!admin && <SideNav />}
        <main id="main" className="main">
          <Routes routes={ROUTES} fallback={NotFound} />
          {!admin && <Footer />}
        </main>
      </div>
      {!admin && !path.startsWith('/ai') && <ChatWidget />}
      {!admin && <BottomNav />}
    </>
  );
}

export default function App() {
  return (
    <RouterProvider>
      <AuthProvider>
        <PlaceProvider>
          <StepUpProvider>
            <BusinessModalProvider>
              <Shell />
            </BusinessModalProvider>
          </StepUpProvider>
        </PlaceProvider>
      </AuthProvider>
    </RouterProvider>
  );
}
