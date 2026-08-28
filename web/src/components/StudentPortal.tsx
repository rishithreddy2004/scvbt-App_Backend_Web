import React, { useState, useEffect } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { api, getShareableUrl, type CertificateItem } from '../services/api';
import { CertificateView, ViewCertificateButton } from './CertificateView';

export const StudentPortal: React.FC = () => {
  const [loading, setLoading] = useState(true);
  const [dashboard, setDashboard] = useState<any>(null);
  const [profile, setProfile] = useState<any>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCert, setSelectedCert] = useState<CertificateItem | null>(null);
  const [showDesignedCert, setShowDesignedCert] = useState<CertificateItem | null>(null);
  const [copiedUuid, setCopiedUuid] = useState<string | null>(null);

  useEffect(() => {
    fetchDashboard();
    fetchProfile();
  }, []);

  const fetchProfile = async () => {
    const res = await api.getProfile();
    if (res.success && res.data) setProfile(res.data);
  };

  const fetchDashboard = async () => {
    setLoading(true);
    const res = await api.getStudentDashboard();
    setLoading(false);
    if (res.success && res.data) setDashboard(res.data);
  };

  const certs: CertificateItem[] = dashboard?.recentCredentials || dashboard?.certificates || [];

  const enrichCert = (cert: any) => ({
    ...cert,
    studentName: cert.studentName || cert.student_name || profile?.fullName || profile?.full_name || profile?.name || '',
    institutionName: cert.institutionName || cert.university_name || cert.universityName || cert.issuer ||
      (typeof cert.university === 'string' ? cert.university : cert.university?.name || cert.university?.fullName || cert.university?.full_name) || 'Saveetha University',
  });

  const filteredCerts = certs.filter((c) => {
    const q = searchQuery.toLowerCase();
    return (
      (c.degree || '').toLowerCase().includes(q) ||
      (c.institutionName || '').toLowerCase().includes(q) ||
      (c.uuid || '').toLowerCase().includes(q) ||
      (c.certificateHash || '').toLowerCase().includes(q)
    );
  });

  const handleCopyLink = (uuid: string) => {
    const link = getShareableUrl(uuid);
    navigator.clipboard.writeText(link);
    setCopiedUuid(uuid);
    setTimeout(() => setCopiedUuid(null), 2000);
  };

  return (
    <div className="max-w-4xl mx-auto px-5 py-10">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-8">
        <div>
          <h1 className="text-[22px] font-bold text-white mb-1">Your Certificates</h1>
          <p className="text-[13px] text-neutral-500">
            All credentials issued to your account. Share the QR code or link for instant verification.
          </p>
        </div>
        <button
          onClick={fetchDashboard}
          disabled={loading}
          className="self-start sm:self-center flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg bg-[#181818] hover:bg-[#222] border border-[#262626] text-[12px] font-medium text-neutral-300 hover:text-white transition-colors"
        >
          <svg className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} fill="none" stroke="currentColor" strokeWidth={2} viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
          </svg>
          {loading ? 'Refreshing…' : 'Refresh'}
        </button>
      </div>

      {/* Stats */}
      {dashboard && (
        <div className="grid grid-cols-3 gap-3 mb-6">
          <div className="card p-4">
            <p className="text-[11px] text-neutral-500 mb-1">Total</p>
            <p className="text-[20px] font-bold text-white">{dashboard.summary?.total || certs.length}</p>
          </div>
          <div className="card p-4">
            <p className="text-[11px] text-neutral-500 mb-1">Verified</p>
            <p className="text-[20px] font-bold text-emerald-400">{dashboard.summary?.confirmed || 0}</p>
          </div>
          <div className="card p-4">
            <p className="text-[11px] text-neutral-500 mb-1">Pending</p>
            <p className="text-[20px] font-bold text-amber-400">{dashboard.summary?.pending || 0}</p>
          </div>
        </div>
      )}

      {/* Search Bar */}
      {certs.length > 0 && (
        <div className="mb-6">
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search by degree, institution, or certificate hash…"
            className="w-full px-4 py-2.5 rounded-xl form-input text-[13px]"
          />
        </div>
      )}

      {/* Certificates */}
      {loading ? (
        <div className="py-16 text-center text-[13px] text-neutral-500">Loading your credentials…</div>
      ) : filteredCerts.length === 0 ? (
        <div className="card p-12 text-center">
          <p className="text-[14px] text-neutral-400 font-medium mb-1">
            {certs.length === 0 ? 'No certificates yet' : 'No matching certificates found'}
          </p>
          <p className="text-[12px] text-neutral-600">
            {certs.length === 0
              ? 'Certificates issued by your university or institution will appear here.'
              : 'Try clearing your search query.'}
          </p>
        </div>
      ) : (
        <div className="space-y-3.5">
          {filteredCerts.map((cert) => {
            const verifyUrl = getShareableUrl(cert.uuid);
            return (
              <div
                key={cert.uuid}
                className="card card-hover p-5 transition-all cursor-pointer"
                onClick={() => setSelectedCert(cert)}
              >
                <div className="flex items-start justify-between gap-4">
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2.5 mb-1.5">
                      <h3 className="text-[15px] font-bold text-white truncate">{cert.degree}</h3>
                      <span
                        className={`badge ${
                          cert.status === 'CONFIRMED'
                            ? 'badge-green'
                            : cert.status === 'REVOKED'
                            ? 'badge-red'
                            : 'badge-yellow'
                        }`}
                      >
                        {cert.status === 'CONFIRMED' ? 'Verified' : cert.status === 'REVOKED' ? 'Revoked' : 'Pending'}
                      </span>
                    </div>

                    <p className="text-[12px] text-neutral-400 mb-3">
                      {cert.institutionName || (cert as any).university_name || (cert as any).universityName || ((cert as any).university?.name || (cert as any).university?.fullName) || 'Saveetha University'} · Issued {cert.issueDate || (cert as any).issued_at || (cert as any).issuedAt || (cert as any).created_at || 'Recently'}
                    </p>

                    <div className="flex items-center gap-3">
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          handleCopyLink(cert.uuid);
                        }}
                        className="text-[11px] font-medium text-neutral-400 hover:text-white px-2.5 py-1 rounded bg-[#1a1a1a] hover:bg-[#252525] border border-[#2a2a2a] transition-colors"
                      >
                        {copiedUuid === cert.uuid ? 'Link Copied' : 'Copy Verification Link'}
                      </button>

                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          setSelectedCert(cert);
                        }}
                        className="text-[11px] font-medium text-blue-400 hover:text-blue-300"
                      >
                        View Details & QR →
                      </button>
                      <ViewCertificateButton
                        variant="small"
                        onClick={() => setShowDesignedCert(enrichCert(cert))}
                      />
                    </div>
                  </div>

                  {/* QR Preview */}
                  <div className="shrink-0 p-2 bg-white rounded-xl shadow-md">
                    <QRCodeSVG value={verifyUrl} size={64} level="M" />
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Certificate Details Modal */}
      {selectedCert && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm animate-in fade-in duration-200">
          <div className="w-full max-w-md bg-[#121212] border border-[#262626] rounded-2xl p-6 shadow-2xl space-y-5 text-neutral-200">
            <div className="flex items-center justify-between border-b border-[#262626] pb-3">
              <div>
                <h3 className="text-[16px] font-bold text-white">{selectedCert.degree}</h3>
                <p className="text-[12px] text-neutral-400">
                  {selectedCert.institutionName || (selectedCert as any).university_name || (selectedCert as any).universityName || ((selectedCert as any).university?.name || (selectedCert as any).university?.fullName) || 'Saveetha University'}
                </p>
              </div>
              <button
                onClick={() => setSelectedCert(null)}
                className="text-neutral-400 hover:text-white text-lg p-1"
              >
                ✕
              </button>
            </div>

            {/* High Res QR */}
            <div className="flex flex-col items-center justify-center p-5 bg-white rounded-2xl">
              <QRCodeSVG value={getShareableUrl(selectedCert.uuid)} size={180} level="H" />
              <p className="text-[11px] font-mono text-neutral-600 mt-3 text-center truncate max-w-full">
                UUID: {selectedCert.uuid}
              </p>
            </div>

            {/* Cryptographic Details */}
            <div className="p-4 bg-[#181818] rounded-xl border border-[#262626] space-y-2.5 text-[12px]">
              <div>
                <span className="text-neutral-500 block text-[11px]">Certificate Hash</span>
                <span className="font-mono text-neutral-300 break-all text-[11px]">
                  {selectedCert.certificateHash || (selectedCert as any).certificate_hash || 'Pending Generation'}
                </span>
              </div>

              {(selectedCert.blockchainTxHash || (selectedCert as any).blockchain_tx_hash || (selectedCert as any).transaction_hash) && (
                <div>
                  <span className="text-neutral-500 block text-[11px]">Blockchain Tx Hash</span>
                  <span className="font-mono text-blue-400 break-all text-[11px]">
                    {selectedCert.blockchainTxHash || (selectedCert as any).blockchain_tx_hash || (selectedCert as any).transaction_hash}
                  </span>
                </div>
              )}

              <div className="flex justify-between text-[11px] text-neutral-400 pt-1 border-t border-[#262626]">
                <span>Status: <strong className="text-emerald-400">{selectedCert.status}</strong></span>
                <span>Issue Date: {selectedCert.issueDate || (selectedCert as any).issued_at || (selectedCert as any).issuedAt || (selectedCert as any).created_at || 'Recently'}</span>
              </div>
            </div>

            {/* Modal Actions */}
            <div className="flex items-center justify-between gap-3 pt-2">
              <button
                type="button"
                onClick={() => handleCopyLink(selectedCert.uuid)}
                className="flex-1 py-2.5 bg-[#1a1a1a] hover:bg-[#252525] border border-[#2a2a2a] text-white rounded-xl text-[12px] font-medium transition-colors text-center"
              >
                {copiedUuid === selectedCert.uuid ? 'Link Copied' : 'Copy Shareable Link'}
              </button>

              <button
                type="button"
                onClick={() => setSelectedCert(null)}
                className="px-5 py-2.5 bg-blue-600 hover:bg-blue-500 text-white rounded-xl text-[12px] font-semibold transition-colors"
              >
                Done
              </button>
            </div>
            
            <div className="pt-2 border-t border-[#262626]">
              <ViewCertificateButton
                variant="primary"
                className="w-full justify-center"
                onClick={() => setShowDesignedCert(enrichCert(selectedCert))}
              />
            </div>
          </div>
        </div>
      )}

      {showDesignedCert && (
        <CertificateView
          certificate={showDesignedCert}
          onClose={() => setShowDesignedCert(null)}
        />
      )}
    </div>
  );
};
