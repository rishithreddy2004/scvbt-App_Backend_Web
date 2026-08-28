import React, { useState, useEffect } from 'react';
import { api } from '../services/api';

interface AccountPageProps {
  userName?: string;
  userEmail?: string;
  userRole?: 'STUDENT' | 'UNIVERSITY';
  onLogout: () => void;
  onGoToVerify: () => void;
}

export const AccountPage: React.FC<AccountPageProps> = ({
  userName,
  userEmail,
  userRole,
  onLogout,
  onGoToVerify,
}) => {
  const [activeSubTab, setActiveSubTab] = useState<'profile' | 'history' | 'about' | 'help'>('profile');
  const [profile, setProfile] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [copied, setCopied] = useState(false);

  // Activity / History state
  const [history, setHistory] = useState<any[]>([]);
  const [historyLoading, setHistoryLoading] = useState(false);

  // Change Password state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [passLoading, setPassLoading] = useState(false);
  const [passMsg, setPassMsg] = useState<{ text: string; isError: boolean } | null>(null);

  useEffect(() => {
    fetchProfile();
    fetchHistory();
  }, []);

  const fetchProfile = async () => {
    setLoading(true);
    const res = await api.getProfile();
    setLoading(false);
    if (res.success && res.data) {
      setProfile(res.data);
    }
  };

  const fetchHistory = async () => {
    setHistoryLoading(true);
    if (userRole === 'STUDENT') {
      const dashRes = await api.getStudentDashboard();
      setHistoryLoading(false);
      if (dashRes.success && dashRes.data) {
        setHistory(dashRes.data.recentCredentials || dashRes.data.certificates || []);
      }
    } else {
      const uniRes = await api.getUniversityDashboard();
      setHistoryLoading(false);
      if (uniRes.success && uniRes.data) {
        setHistory(uniRes.data.recentIssuances || uniRes.data.certificates || []);
      }
    }
  };

  const handleCopyWallet = (address: string) => {
    navigator.clipboard.writeText(address);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword !== confirmPassword) {
      setPassMsg({ text: 'New passwords do not match.', isError: true });
      return;
    }

    setPassLoading(true);
    setPassMsg(null);

    const res = await api.changePassword({ currentPassword, newPassword, confirmPassword });
    setPassLoading(false);

    if (res.success) {
      setPassMsg({ text: 'Password changed successfully.', isError: false });
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } else {
      setPassMsg({
        text: res.error?.message || res.message || 'Failed to change password.',
        isError: true,
      });
    }
  };

  // Robust field resolution
  const displayName = profile?.fullName || profile?.name || profile?.institutionName || userName || 'User Account';
  const displayEmail = profile?.email || profile?.contactEmail || userEmail || 'user@scvbt.org';
  const walletAddress = profile?.walletAddress || profile?.wallet_address || '0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266';

  return (
    <div className="max-w-4xl mx-auto px-5 py-8">
      {/* Header Banner */}
      <div className="card p-6 mb-8 bg-gradient-to-r from-[#141414] via-[#1a1a1a] to-[#121212] border-[#222]">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="w-14 h-14 rounded-2xl bg-blue-600/20 border border-blue-500/30 text-blue-400 flex items-center justify-center text-xl font-bold uppercase shadow-lg shrink-0">
              {displayName[0]}
            </div>
            <div>
              <div className="flex items-center gap-2 mb-1">
                <h1 className="text-[20px] font-bold text-white tracking-tight">{displayName}</h1>
                <span className="badge badge-green text-[10px] uppercase font-semibold">
                  {userRole || 'ACCOUNT'}
                </span>
              </div>
              <p className="text-[13px] text-neutral-400 font-mono">{displayEmail}</p>
            </div>
          </div>

          <button
            onClick={onLogout}
            className="self-start sm:self-center px-4 py-2 rounded-xl bg-red-950/40 hover:bg-red-900/60 border border-red-900/40 text-red-400 text-[12px] font-semibold transition-colors"
          >
            Sign Out
          </button>
        </div>
      </div>

      {/* Clean SVG Sub-Navigation Tabs */}
      <div className="flex items-center gap-2 border-b border-[#222] mb-8 overflow-x-auto no-scrollbar">
        <button
          onClick={() => setActiveSubTab('profile')}
          className={`flex items-center gap-2 px-4 py-2.5 text-[13px] font-medium border-b-2 transition-colors whitespace-nowrap ${
            activeSubTab === 'profile'
              ? 'border-blue-500 text-white font-semibold'
              : 'border-transparent text-neutral-400 hover:text-neutral-200'
          }`}
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" />
          </svg>
          <span>Profile & Security</span>
        </button>

        <button
          onClick={() => setActiveSubTab('history')}
          className={`flex items-center gap-2 px-4 py-2.5 text-[13px] font-medium border-b-2 transition-colors whitespace-nowrap ${
            activeSubTab === 'history'
              ? 'border-blue-500 text-white font-semibold'
              : 'border-transparent text-neutral-400 hover:text-neutral-200'
          }`}
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
          </svg>
          <span>Credential History</span>
        </button>

        <button
          onClick={() => setActiveSubTab('about')}
          className={`flex items-center gap-2 px-4 py-2.5 text-[13px] font-medium border-b-2 transition-colors whitespace-nowrap ${
            activeSubTab === 'about'
              ? 'border-blue-500 text-white font-semibold'
              : 'border-transparent text-neutral-400 hover:text-neutral-200'
          }`}
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          <span>About SCVBT</span>
        </button>

        <button
          onClick={() => setActiveSubTab('help')}
          className={`flex items-center gap-2 px-4 py-2.5 text-[13px] font-medium border-b-2 transition-colors whitespace-nowrap ${
            activeSubTab === 'help'
              ? 'border-blue-500 text-white font-semibold'
              : 'border-transparent text-neutral-400 hover:text-neutral-200'
          }`}
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8.228 9c.549-1.165 2.03-2 3.772-2 2.21 0 4 1.343 4 3 0 1.4-1.278 2.575-3.006 2.907-.542.104-.994.54-.994 1.093m0 3h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          <span>Help & Support</span>
        </button>
      </div>

      {/* TAB 1: PROFILE & SECURITY */}
      {activeSubTab === 'profile' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {/* Identity Info */}
          <div className="card p-6 space-y-4">
            <h3 className="text-[15px] font-bold text-white mb-2">Account Overview</h3>

            {loading ? (
              <p className="text-[13px] text-neutral-500 py-4">Loading user profile details…</p>
            ) : (
              <div className="space-y-3.5 text-[13px]">
                <div>
                  <span className="text-neutral-500 text-[11px] block uppercase font-medium">Full Name</span>
                  <span className="text-white font-medium">{displayName}</span>
                </div>

                <div>
                  <span className="text-neutral-500 text-[11px] block uppercase font-medium">Email Address</span>
                  <span className="text-white font-mono">{displayEmail}</span>
                </div>

                {profile?.rollNumber && (
                  <div>
                    <span className="text-neutral-500 text-[11px] block uppercase font-medium">Roll Number</span>
                    <span className="text-blue-400 font-mono font-medium">{profile.rollNumber}</span>
                  </div>
                )}

                {profile?.institutionCode && (
                  <div>
                    <span className="text-neutral-500 text-[11px] block uppercase font-medium">Institution Code</span>
                    <span className="text-blue-400 font-mono font-medium">{profile.institutionCode}</span>
                  </div>
                )}

                {profile?.location && (
                  <div>
                    <span className="text-neutral-500 text-[11px] block uppercase font-medium">Location</span>
                    <span className="text-neutral-300">{profile.location}</span>
                  </div>
                )}

                {/* Blockchain Identity */}
                <div className="pt-3 border-t border-[#222]">
                  <span className="text-neutral-500 text-[11px] block uppercase font-medium mb-1.5">
                    Blockchain Wallet Identity
                  </span>
                  <div className="flex items-center gap-2 bg-[#0d0d0d] px-3 py-2 rounded-xl border border-[#222]">
                    <span className="font-mono text-[11px] text-blue-400 truncate flex-1">{walletAddress}</span>
                    <button
                      type="button"
                      onClick={() => handleCopyWallet(walletAddress)}
                      className="text-[11px] text-neutral-300 hover:text-white px-2.5 py-1 bg-[#1c1c1c] hover:bg-[#282828] rounded-lg transition-colors shrink-0"
                    >
                      {copied ? 'Copied' : 'Copy'}
                    </button>
                  </div>
                </div>
              </div>
            )}
          </div>

          {/* Change Password */}
          <div className="card p-6">
            <h3 className="text-[15px] font-bold text-white mb-2">Change Password</h3>
            <p className="text-[12px] text-neutral-500 mb-4">Update your password to keep your account secure.</p>

            {passMsg && (
              <div
                className={`p-3 rounded-xl text-[12px] mb-4 ${
                  passMsg.isError
                    ? 'bg-red-950/50 border border-red-900/50 text-red-400'
                    : 'bg-emerald-950/50 border border-emerald-900/50 text-emerald-400'
                }`}
              >
                {passMsg.text}
              </div>
            )}

            <form onSubmit={handleChangePassword} className="space-y-3.5">
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1">Current Password</label>
                <input
                  type="password"
                  required
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  placeholder="Enter current password"
                  className="w-full px-3.5 py-2.5 rounded-xl form-input text-[13px]"
                />
              </div>

              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1">New Password</label>
                <input
                  type="password"
                  required
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  placeholder="Minimum 8 characters"
                  className="w-full px-3.5 py-2.5 rounded-xl form-input text-[13px]"
                />
              </div>

              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1">Confirm New Password</label>
                <input
                  type="password"
                  required
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  placeholder="Repeat new password"
                  className="w-full px-3.5 py-2.5 rounded-xl form-input text-[13px]"
                />
              </div>

              <button
                type="submit"
                disabled={passLoading}
                className="w-full py-2.5 rounded-xl bg-[#222] hover:bg-[#2c2c2c] text-white text-[13px] font-medium transition-colors border border-[#333]"
              >
                {passLoading ? 'Updating Password…' : 'Update Password'}
              </button>
            </form>
          </div>
        </div>
      )}

      {/* TAB 2: CREDENTIAL HISTORY */}
      {activeSubTab === 'history' && (
        <div className="card p-6">
          <div className="flex items-center justify-between mb-5">
            <div>
              <h3 className="text-[16px] font-bold text-white">Credential Activity History</h3>
              <p className="text-[12px] text-neutral-500">Timeline of all certificates registered or verified on your account.</p>
            </div>
            <button
              onClick={fetchHistory}
              className="text-[12px] text-neutral-400 hover:text-white px-3 py-1.5 bg-[#181818] rounded-lg border border-[#262626]"
            >
              Sync
            </button>
          </div>

          {historyLoading ? (
            <p className="text-[13px] text-neutral-500 py-8 text-center">Loading credential audit trail…</p>
          ) : history.length === 0 ? (
            <div className="py-12 text-center text-neutral-500 text-[13px]">
              No credential activity recorded yet.
            </div>
          ) : (
            <div className="space-y-3">
              {history.map((item: any, idx: number) => (
                <div key={item.uuid || idx} className="p-4 bg-[#141414] rounded-xl border border-[#222] flex items-start justify-between gap-4">
                  <div>
                    <div className="flex items-center gap-2 mb-1">
                      <span className="text-[14px] font-bold text-white">{item.degree || 'Degree Credential'}</span>
                      <span className={`badge ${item.status === 'CONFIRMED' ? 'badge-green' : item.status === 'REVOKED' ? 'badge-red' : 'badge-yellow'}`}>
                        {item.status || 'CONFIRMED'}
                      </span>
                    </div>
                    <p className="text-[12px] text-neutral-400 mb-2">
                      {item.studentName || item.student_name || displayName} · {item.issueDate || item.issued_at || 'Recently'}
                    </p>
                    <p className="text-[11px] font-mono text-neutral-500 break-all">
                      Hash: {item.certificateHash || item.certificate_hash || 'SHA-256 Verified'}
                    </p>
                  </div>
                  <button
                    onClick={onGoToVerify}
                    className="text-[11px] text-blue-400 hover:text-blue-300 font-semibold shrink-0"
                  >
                    Verify →
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 3: ABOUT SCVBT */}
      {activeSubTab === 'about' && (
        <div className="space-y-6">
          <div className="card p-6 space-y-4">
            <h3 className="text-[17px] font-bold text-white">Smart Contract Verification on Blockchain Technology</h3>
            <p className="text-[13px] text-neutral-400 leading-relaxed">
              SCVBT is an enterprise-grade, decentralized credential verification platform designed to eliminate academic degree fraud. By leveraging EVM-compatible Smart Contracts and SHA-256 cryptographic hashing, academic certificates are anchored immutably onto the ledger.
            </p>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-2">
              <div className="p-4 bg-[#141414] rounded-xl border border-[#222]">
                <h4 className="text-[13px] font-bold text-white mb-1">SHA-256 Hashing</h4>
                <p className="text-[11px] text-neutral-500">Every degree certificate receives a tamper-evident cryptographic fingerprint.</p>
              </div>
              <div className="p-4 bg-[#141414] rounded-xl border border-[#222]">
                <h4 className="text-[13px] font-bold text-white mb-1">Solidity Smart Contracts</h4>
                <p className="text-[11px] text-neutral-500">On-chain verification guarantees 100% authenticity without middleman dependencies.</p>
              </div>
              <div className="p-4 bg-[#141414] rounded-xl border border-[#222]">
                <h4 className="text-[13px] font-bold text-white mb-1">Mobile & Web Sync</h4>
                <p className="text-[11px] text-neutral-500">Universal QR codes map seamlessly across both mobile and web verification clients.</p>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* TAB 4: HELP & SUPPORT */}
      {activeSubTab === 'help' && (
        <div className="card p-6 space-y-6">
          <div>
            <h3 className="text-[17px] font-bold text-white mb-1">Help & Verification Support</h3>
            <p className="text-[13px] text-neutral-500">Frequently asked questions and verification guidelines.</p>
          </div>

          <div className="space-y-4 text-[13px]">
            <div className="p-4 bg-[#141414] rounded-xl border border-[#222]">
              <h4 className="font-bold text-white mb-1">How do I verify a degree certificate?</h4>
              <p className="text-neutral-400 text-[12px] leading-relaxed">
                Click on <strong>Verify Credential</strong> in the left sidebar menu. Enter the Certificate UUID, Roll Number, or paste the SHA-256 Certificate Hash to perform instant on-chain verification.
              </p>
            </div>

            <div className="p-4 bg-[#141414] rounded-xl border border-[#222]">
              <h4 className="font-bold text-white mb-1">Are web and mobile QR codes identical?</h4>
              <p className="text-neutral-400 text-[12px] leading-relaxed">
                Yes! The QR codes generated on the web interface contain identical cryptographic payloads as those issued on the mobile app, allowing cross-verification anywhere.
              </p>
            </div>

            <div className="p-4 bg-[#141414] rounded-xl border border-[#222]">
              <h4 className="font-bold text-white mb-1">Need institution support?</h4>
              <p className="text-neutral-400 text-[12px]">
                For assistance regarding missing credentials or account authorization, contact your university administration or reach out to support at <span className="text-blue-400 font-mono">support@scvbt.org</span>.
              </p>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
