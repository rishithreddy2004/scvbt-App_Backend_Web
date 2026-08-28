import React from 'react';

interface NavbarProps {
  activeTab: string;
  setActiveTab: (tab: any) => void;
  isLoggedIn: boolean;
  userRole?: 'STUDENT' | 'UNIVERSITY';
  userName?: string;
  onLogout: () => void;
  isBackendHealthy: boolean | null;
}

export const Navbar: React.FC<NavbarProps> = ({
  activeTab,
  setActiveTab,
  isLoggedIn,
  userRole,
  userName,
  onLogout,
  isBackendHealthy,
}) => {
  return (
    <header className="sticky top-0 z-40 bg-[#0a0a0a]/90 backdrop-blur-md border-b border-[#1a1a1a]">
      <div className="max-w-5xl mx-auto px-5 h-14 flex items-center justify-between">
        {/* Logo */}
        <button
          onClick={() => setActiveTab(isLoggedIn ? (userRole === 'UNIVERSITY' ? 'university' : 'student') : 'auth')}
          className="text-[15px] font-bold text-white tracking-tight hover:opacity-80 transition-opacity flex items-center gap-2"
        >
          <span>SCVBT</span>
          <span className="text-[10px] uppercase font-semibold px-2 py-0.5 rounded bg-[#1f1f1f] text-neutral-400">
            ChainVerify
          </span>
        </button>

        {/* Right side */}
        <div className="flex items-center gap-3">
          {!isLoggedIn ? (
            <>
              <button
                onClick={() => setActiveTab('verify')}
                className={`text-[13px] font-medium px-3 py-1.5 rounded-lg transition-colors ${
                  activeTab === 'verify'
                    ? 'text-white bg-[#1a1a1a]'
                    : 'text-neutral-400 hover:text-white'
                }`}
              >
                Verify Credential
              </button>

              <button
                onClick={() => setActiveTab('auth')}
                className={`text-[13px] font-medium px-3.5 py-1.5 rounded-lg transition-colors ${
                  activeTab === 'auth'
                    ? 'bg-blue-600 text-white'
                    : 'bg-[#1a1a1a] text-neutral-300 hover:text-white'
                }`}
              >
                Sign In
              </button>
            </>
          ) : (
            <>
              <button
                onClick={() => setActiveTab('verify')}
                className={`text-[13px] font-medium px-3 py-1.5 rounded-lg transition-colors ${
                  activeTab === 'verify'
                    ? 'text-white bg-[#1a1a1a]'
                    : 'text-neutral-400 hover:text-white'
                }`}
              >
                Verify
              </button>

              <button
                onClick={() => setActiveTab(userRole === 'UNIVERSITY' ? 'university' : 'student')}
                className={`text-[13px] font-medium px-3 py-1.5 rounded-lg transition-colors ${
                  activeTab === 'student' || activeTab === 'university'
                    ? 'text-white bg-[#1a1a1a]'
                    : 'text-neutral-400 hover:text-white'
                }`}
              >
                Dashboard
              </button>

              <div className="w-px h-4 bg-[#262626]" />

              {/* Dedicated Account Page Tab Button */}
              <button
                type="button"
                onClick={() => setActiveTab('account')}
                className={`flex items-center gap-2 px-3 py-1.5 rounded-lg border transition-all text-left ${
                  activeTab === 'account'
                    ? 'bg-[#222] border-[#333] text-white'
                    : 'bg-[#141414] hover:bg-[#1f1f1f] border-[#222] text-neutral-300'
                }`}
              >
                <div className="w-5 h-5 rounded-full bg-blue-600/20 text-blue-400 border border-blue-500/30 flex items-center justify-center text-[10px] font-bold uppercase">
                  {(userName || 'U')[0]}
                </div>
                <span className="text-[12px] font-medium max-w-[120px] truncate">
                  {userName || 'Account'}
                </span>
              </button>

              <button
                onClick={onLogout}
                className="text-[12px] text-neutral-500 hover:text-red-400 transition-colors px-1"
              >
                Log out
              </button>
            </>
          )}

          <div 
            className={`w-2 h-2 rounded-full shrink-0 ${
              isBackendHealthy === true ? 'bg-emerald-500' :
              isBackendHealthy === false ? 'bg-red-500' : 'bg-neutral-600'
            }`}
            title={isBackendHealthy === true ? 'Connected to SCVBT Backend' : isBackendHealthy === false ? 'Backend Offline' : 'Connecting...'}
          />
        </div>
      </div>
    </header>
  );
};
