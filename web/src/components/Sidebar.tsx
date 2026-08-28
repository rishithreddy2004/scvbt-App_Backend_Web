import React from 'react';

interface SidebarProps {
  activeTab: string;
  setActiveTab: (tab: any) => void;
  userRole?: 'STUDENT' | 'UNIVERSITY';
  userName?: string;
  userEmail?: string;
  isCollapsed: boolean;
  setIsCollapsed: (collapsed: boolean | ((prev: boolean) => boolean)) => void;
  onLogout: () => void;
}

export const Sidebar: React.FC<SidebarProps> = ({
  activeTab,
  setActiveTab,
  userRole,
  userName,
  userEmail,
  isCollapsed,
  setIsCollapsed,
  onLogout,
}) => {
  const dashTab = userRole === 'UNIVERSITY' ? 'university' : 'student';
  const isDash = activeTab === 'student' || activeTab === 'university';

  const navItems = [
    {
      id: dashTab,
      label: 'Dashboard',
      active: isDash,
      icon: (
        <svg className="w-[18px] h-[18px]" fill="none" stroke="currentColor" strokeWidth={1.8} viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" d="M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-4 0a1 1 0 01-1-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 01-1 1h-2z" />
        </svg>
      ),
    },
    {
      id: 'verify',
      label: 'Verify Credential',
      active: activeTab === 'verify',
      icon: (
        <svg className="w-[18px] h-[18px]" fill="none" stroke="currentColor" strokeWidth={1.8} viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
        </svg>
      ),
    },
    {
      id: 'account',
      label: 'Account',
      active: activeTab === 'account',
      icon: (
        <svg className="w-[18px] h-[18px]" fill="none" stroke="currentColor" strokeWidth={1.8} viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" d="M5.121 17.804A13.937 13.937 0 0112 16c2.5 0 4.847.655 6.879 1.804M15 10a3 3 0 11-6 0 3 3 0 016 0zm6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
        </svg>
      ),
    },
  ];

  return (
    <aside
      className={`fixed top-0 left-0 bottom-0 z-40 flex flex-col justify-between bg-[#0c0c0c] border-r border-[#1a1a1a] transition-all duration-300 ${
        isCollapsed ? 'w-16' : 'w-60'
      }`}
    >
      {/* Brand */}
      <div>
        <div className="h-14 flex items-center justify-between px-3 border-b border-[#1a1a1a]">
          {!isCollapsed && (
            <button onClick={() => setActiveTab(dashTab)} className="flex items-center gap-2.5 pl-1">
              <div className="w-7 h-7 rounded-lg bg-blue-600 flex items-center justify-center shrink-0">
                <svg className="w-4 h-4 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2.2} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
                </svg>
              </div>
              <span className="text-[14px] font-bold text-white tracking-tight">SCVBT</span>
            </button>
          )}
          {isCollapsed && (
            <div className="w-7 h-7 rounded-lg bg-blue-600 flex items-center justify-center mx-auto shrink-0">
              <svg className="w-4 h-4 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2.2} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
              </svg>
            </div>
          )}
          {!isCollapsed && (
            <button
              onClick={() => setIsCollapsed(true)}
              className="p-1 rounded text-neutral-500 hover:text-neutral-200 transition-colors"
              title="Collapse"
            >
              <svg className="w-4 h-4" fill="none" stroke="currentColor" strokeWidth={2} viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" d="M11 19l-7-7 7-7" />
              </svg>
            </button>
          )}
        </div>

        {/* Navigation */}
        <nav className="p-2 mt-1 space-y-0.5">
          {navItems.map((item) => (
            <button
              key={item.id}
              onClick={() => setActiveTab(item.id)}
              className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg text-[13px] font-medium transition-all ${
                item.active
                  ? 'bg-blue-600/10 text-blue-400'
                  : 'text-neutral-400 hover:text-neutral-100 hover:bg-[#151515]'
              } ${isCollapsed ? 'justify-center' : ''}`}
              title={isCollapsed ? item.label : undefined}
            >
              <span className="shrink-0">{item.icon}</span>
              {!isCollapsed && <span>{item.label}</span>}
            </button>
          ))}
        </nav>
      </div>

      {/* Bottom: user card + sign out */}
      <div className="p-2 border-t border-[#1a1a1a]">
        {!isCollapsed ? (
          <div className="p-2.5 bg-[#111] rounded-lg flex items-center gap-3 mb-1.5">
            <div className="w-8 h-8 rounded-full bg-blue-600/15 text-blue-400 border border-blue-500/20 flex items-center justify-center font-bold text-[11px] uppercase shrink-0">
              {(userName || 'U')[0]}
            </div>
            <div className="min-w-0 flex-1">
              <div className="text-[12px] font-semibold text-neutral-200 truncate">{userName || 'Account'}</div>
              <div className="text-[10px] text-neutral-500 font-mono truncate">{userEmail || ''}</div>
            </div>
          </div>
        ) : (
          <div
            className="w-8 h-8 rounded-full bg-blue-600/15 text-blue-400 border border-blue-500/20 flex items-center justify-center font-bold text-[11px] uppercase mx-auto mb-1.5"
            title={userName || 'Account'}
          >
            {(userName || 'U')[0]}
          </div>
        )}

        <button
          onClick={onLogout}
          className={`w-full flex items-center gap-3 px-3 py-2 rounded-lg text-[12px] font-medium text-neutral-500 hover:text-red-400 hover:bg-red-950/15 transition-all ${
            isCollapsed ? 'justify-center' : ''
          }`}
          title="Sign Out"
        >
          <svg className="w-4 h-4 shrink-0" fill="none" stroke="currentColor" strokeWidth={1.8} viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" />
          </svg>
          {!isCollapsed && <span>Sign Out</span>}
        </button>

      </div>
    </aside>
  );
};
