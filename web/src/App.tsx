import React, { useState, useEffect } from 'react';
import { Sidebar } from './components/Sidebar';
import { AuthScreen } from './components/AuthScreen';
import { VerificationSection } from './components/VerificationSection';
import { StudentPortal } from './components/StudentPortal';
import { UniversityPortal } from './components/UniversityPortal';
import { AccountPage } from './components/AccountPage';
import { Footer } from './components/Footer';
import { api } from './services/api';

export const App: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'auth' | 'verify' | 'student' | 'university' | 'account'>(
    new URLSearchParams(window.location.search).has('uuid') ? 'verify' : 'auth'
  );
  const [isLoggedIn, setIsLoggedIn] = useState(false);
  const [userRole, setUserRole] = useState<'STUDENT' | 'UNIVERSITY'>('STUDENT');
  const [userName, setUserName] = useState<string | undefined>(undefined);
  const [userEmail, setUserEmail] = useState<string | undefined>(undefined);

  const [isCollapsed, setIsCollapsed] = useState(false);

  useEffect(() => {
    const searchParams = new URLSearchParams(window.location.search);
    const uuid = searchParams.get('uuid');
    
    // Attempt to automatically open the native mobile app if scanning on a phone
    if (uuid) {
      const isMobile = /iPhone|iPad|iPod|Android/i.test(navigator.userAgent);
      if (isMobile) {
        // Fallback timeout to prevent getting stuck if app is not installed
        const now = Date.now();
        setTimeout(() => {
          if (Date.now() - now < 2000) {
            // User is still here, app didn't open. They will just use the web version.
          }
        }, 1500);
        window.location.href = `scvbt://verify?uuid=${uuid}`;
      }
    }

    const token = api.getToken();
    if (token) {
      setIsLoggedIn(true);
      fetchProfile();
    }
  }, []);

  const fetchProfile = async () => {
    const res = await api.getProfile();
    if (res.success && res.data) {
      const role = (res.data.role || 'STUDENT') as 'STUDENT' | 'UNIVERSITY';
      setUserRole(role);
      setUserName(res.data.fullName || res.data.name || res.data.institutionName || undefined);
      setUserEmail(res.data.email || res.data.contactEmail || undefined);
      setActiveTab((prev) => (prev === 'account' ? 'account' : (role === 'UNIVERSITY' ? 'university' : 'student')));
    }
  };

  const handleLoginSuccess = (role: 'STUDENT' | 'UNIVERSITY', name?: string, email?: string) => {
    setIsLoggedIn(true);
    setUserRole(role);
    if (name) setUserName(name);
    if (email) setUserEmail(email);
    fetchProfile();
    setActiveTab(role === 'UNIVERSITY' ? 'university' : 'student');
  };

  const handleLogout = async () => {
    await api.logout();
    setIsLoggedIn(false);
    setUserName(undefined);
    setUserEmail(undefined);
    setActiveTab('auth');
  };

  // Pre-login: full-width centered layout, no sidebar
  if (!isLoggedIn) {
    return (
      <div className="min-h-screen bg-[#0a0a0a] text-neutral-100 flex flex-col">
        {/* Minimal top bar */}
        <header className="sticky top-0 z-40 h-14 bg-[#0a0a0a]/90 backdrop-blur-md border-b border-[#1a1a1a] px-6 flex items-center justify-between">
          <button
            onClick={() => setActiveTab('auth')}
            className="flex items-center gap-2.5"
          >
            <div className="w-7 h-7 rounded-lg bg-blue-600 flex items-center justify-center">
              <svg className="w-4 h-4 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2.2} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
              </svg>
            </div>
            <span className="text-[15px] font-bold text-white tracking-tight">SCVBT</span>
          </button>

          <div className="flex items-center gap-3">
            <button
              onClick={() => setActiveTab('verify')}
              className={`text-[13px] font-medium px-3.5 py-1.5 rounded-lg transition-colors ${
                activeTab === 'verify' ? 'text-white bg-[#1e1e1e]' : 'text-neutral-400 hover:text-white'
              }`}
            >
              Verify Credential
            </button>
            <button
              onClick={() => setActiveTab('auth')}
              className={`text-[13px] font-medium px-3.5 py-1.5 rounded-lg transition-colors ${
                activeTab === 'auth' ? 'bg-blue-600 text-white' : 'bg-[#1a1a1a] text-neutral-300 hover:text-white'
              }`}
            >
              Sign In
            </button>
          </div>
        </header>

        <main className="flex-1">
          {activeTab === 'auth' && (
            <AuthScreen onLoginSuccess={handleLoginSuccess} onGoToVerify={() => setActiveTab('verify')} />
          )}
          {activeTab === 'verify' && <VerificationSection />}
        </main>
        <Footer />
      </div>
    );
  }

  // Post-login: sidebar layout
  return (
    <div className="min-h-screen bg-[#0a0a0a] text-neutral-100 flex">
      <Sidebar
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        userRole={userRole}
        userName={userName}
        userEmail={userEmail}
        isCollapsed={isCollapsed}
        setIsCollapsed={setIsCollapsed}
        onLogout={handleLogout}
      />

      <div className={`flex-1 flex flex-col min-w-0 transition-all duration-300 ${isCollapsed ? 'ml-16' : 'ml-60'}`}>
        {/* Top header bar */}
        <header className="sticky top-0 z-30 h-14 bg-[#0a0a0a]/90 backdrop-blur-md border-b border-[#1a1a1a] px-6 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setIsCollapsed((p) => !p)}
              className="p-1.5 rounded-lg text-neutral-400 hover:text-white hover:bg-[#161616] transition-colors"
            >
              <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M4 6h16M4 12h16M4 18h16" />
              </svg>
            </button>
            <h2 className="text-[14px] font-semibold text-neutral-200">
              {activeTab === 'student' ? 'Student Portal' :
               activeTab === 'university' ? 'University Portal' :
               activeTab === 'verify' ? 'Verify Credential' :
               activeTab === 'account' ? 'Account' : ''}
            </h2>
          </div>

          <div className="flex items-center gap-3">
            <button
              onClick={() => setActiveTab('account')}
              className={`flex items-center gap-2 px-2.5 py-1.5 rounded-lg border transition-all ${
                activeTab === 'account'
                  ? 'bg-[#1e1e1e] border-[#333] text-white'
                  : 'bg-transparent border-transparent hover:bg-[#161616] text-neutral-400 hover:text-white'
              }`}
            >
              <div className="w-6 h-6 rounded-full bg-blue-600/20 text-blue-400 border border-blue-500/30 flex items-center justify-center text-[10px] font-bold uppercase">
                {(userName || 'U')[0]}
              </div>
              <span className="text-[12px] font-medium max-w-[120px] truncate hidden sm:block">
                {userName || 'Account'}
              </span>
            </button>
          </div>
        </header>

        <main className="flex-1 p-6">
          {activeTab === 'verify' && <VerificationSection />}
          {activeTab === 'student' && <StudentPortal />}
          {activeTab === 'university' && <UniversityPortal />}
          {activeTab === 'account' && (
            <AccountPage
              userName={userName}
              userEmail={userEmail}
              userRole={userRole}
              onLogout={handleLogout}
              onGoToVerify={() => setActiveTab('verify')}
            />
          )}
        </main>
        <Footer />
      </div>
    </div>
  );
};

export default App;
