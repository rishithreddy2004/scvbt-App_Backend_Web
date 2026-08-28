import React, { useState, useEffect } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { api, getShareableUrl } from '../services/api';
import { CertificateView, ViewCertificateButton } from './CertificateView';

export const UniversityPortal: React.FC = () => {
  const [dashboard, setDashboard] = useState<any>(null);
  const [network, setNetwork] = useState<any>(null);
  const [gas, setGas] = useState<any>(null);
  const [profile, setProfile] = useState<any>(null);
  const [searchQuery, setSearchQuery] = useState('');

  // Issue form
  const [studentName, setStudentName] = useState('');
  const [rollNumber, setRollNumber] = useState('');
  const [degree, setDegree] = useState('');
  const [grade, setGrade] = useState('');
  const [passingYear, setPassingYear] = useState(new Date().getFullYear());
  const [certificateType, setCertificateType] = useState('Degree');

  const [issuing, setIssuing] = useState(false);
  const [issued, setIssued] = useState<any>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Revoke
  const [showRevoke, setShowRevoke] = useState(false);
  const [revokeUuid, setRevokeUuid] = useState('');
  const [revokeReason, setRevokeReason] = useState('');
  const [revoking, setRevoking] = useState(false);

  // Selected Cert Modal
  const [selectedCert, setSelectedCert] = useState<any>(null);
  const [showDesignedCert, setShowDesignedCert] = useState<any>(null);
  const [copiedUuid, setCopiedUuid] = useState<string | null>(null);

  // Bulk upload
  const [showBulk, setShowBulk] = useState(false);
  const [bulkFile, setBulkFile] = useState<File | null>(null);
  const [bulkValidating, setBulkValidating] = useState(false);
  const [bulkIssuing, setBulkIssuing] = useState(false);
  const [bulkValidated, setBulkValidated] = useState<any>(null); // { validRows, invalidRows, validData, sourceFileName }
  const [bulkResult, setBulkResult] = useState<any>(null);
  const [bulkError, setBulkError] = useState<string | null>(null);
  const bulkInputRef = React.useRef<HTMLInputElement>(null);

  useEffect(() => {
    fetchDashboard();
    fetchNetworkInfo();
    fetchProfile();
  }, []);

  const fetchProfile = async () => {
    const res = await api.getProfile();
    if (res.success && res.data) setProfile(res.data);
  };

  const fetchDashboard = async () => {
    const res = await api.getUniversityDashboard();
    if (res.success && res.data) setDashboard(res.data);
  };

  const fetchNetworkInfo = async () => {
    try {
      const netRes = await api.getNetwork();
      if (netRes.success && netRes.data) setNetwork(netRes.data);

      const gasRes = await api.getGas();
      if (gasRes.success && gasRes.data) setGas(gasRes.data);
    } catch {
      // optional blockchain network status fallback
    }
  };

  const handleIssue = async (e: React.FormEvent) => {
    e.preventDefault();
    setIssuing(true);
    setErrorMsg(null);
    setIssued(null);

    const issueRes = await api.issueCertificate({
      studentName,
      rollNumber,
      degree,
      programme: degree,
      certificateType,
      grade,
      passingYear
    });
    if (!issueRes.success || !issueRes.data) {
      setIssuing(false);
      setErrorMsg(issueRes.error?.message || issueRes.message || 'Failed to create certificate.');
      return;
    }

    const cert = issueRes.data;
    const recordRes = await api.recordCertificate(cert.id);
    setIssuing(false);

    if (recordRes.success) {
      setIssued({ ...cert, blockchainTxHash: recordRes.data?.blockchainTxHash || recordRes.data?.txHash });
      setStudentName(''); setRollNumber(''); setDegree(''); setGrade(''); setPassingYear(new Date().getFullYear());
      fetchDashboard();
    } else {
      setErrorMsg('Certificate saved but blockchain recording failed: ' + (recordRes.error?.message || recordRes.message || 'Error'));
    }
  };

  const handleRevoke = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!revokeUuid || !revokeReason) return;
    setRevoking(true);
    const res = await api.revokeCertificate(revokeUuid, revokeReason);
    setRevoking(false);
    if (res.success) {
      setShowRevoke(false);
      setRevokeUuid('');
      setRevokeReason('');
      fetchDashboard();
    } else {
      alert('Revocation failed: ' + (res.error?.message || res.message || 'Error'));
    }
  };

  const handleCopyLink = (uuid: string) => {
    const link = getShareableUrl(uuid);
    navigator.clipboard.writeText(link);
    setCopiedUuid(uuid);
    setTimeout(() => setCopiedUuid(null), 2000);
  };

  const handleBulkValidate = async (file: File) => {
    setBulkValidating(true);
    setBulkError(null);
    setBulkValidated(null);
    setBulkResult(null);
    const res = await api.uploadBulkValidate(file);
    setBulkValidating(false);
    if (res.success && res.data) {
      setBulkValidated(res.data);
    } else {
      setBulkError(res.error?.message || res.message || 'Validation failed.');
    }
  };

  const handleBulkIssue = async () => {
    if (!bulkValidated?.validData?.length) return;
    setBulkIssuing(true);
    setBulkError(null);
    const res = await api.createBulkBatch(bulkValidated.validData, bulkValidated.sourceFileName || bulkFile?.name || 'upload');
    setBulkIssuing(false);
    if (res.success && res.data) {
      setBulkResult(res.data);
      setBulkValidated(null);
      setBulkFile(null);
      fetchDashboard();
    } else {
      setBulkError(res.error?.message || res.message || 'Batch creation failed.');
    }
  };

  const issuedList: any[] = dashboard?.recentIssuances || dashboard?.certificates || [];
  const universityName: string = profile?.name || profile?.full_name || profile?.institutionName || profile?.institution_name || '';

  const enrichCert = (cert: any) => ({
    ...cert,
    institutionName: universityName ||
      cert.university_name ||
      (typeof cert.university === 'string' ? cert.university : cert.university?.name) || 'University',
  });

  const filteredIssued = issuedList.filter((item) => {
    const q = searchQuery.toLowerCase();
    return (
      (item.studentName || item.student_name || '').toLowerCase().includes(q) ||
      (item.rollNumber || item.roll_number || '').toLowerCase().includes(q) ||
      (item.degree || '').toLowerCase().includes(q) ||
      (item.uuid || '').toLowerCase().includes(q)
    );
  });

  return (
    <div className="max-w-4xl mx-auto px-5 py-10">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-8">
        <div>
          <h1 className="text-[22px] font-bold text-white mb-1">University Dashboard</h1>
          <p className="text-[13px] text-neutral-500">Issue credentials directly onto the SCVBT blockchain ledger.</p>
        </div>
        <div className="flex items-center gap-2">
          <button
            onClick={() => setShowRevoke(!showRevoke)}
            className="text-[12px] text-neutral-400 hover:text-red-400 px-3 py-1.5 rounded-lg border border-[#1f1f1f] hover:border-red-900/50 transition-all bg-[#121212]"
          >
            {showRevoke ? 'Close Revocation' : 'Revoke Certificate'}
          </button>
        </div>
      </div>

      {/* Stats & Network Info */}
      <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 mb-8">
        <div className="card p-4">
          <p className="text-[11px] text-neutral-500 mb-1">Total Issued</p>
          <p className="text-[20px] font-bold text-white">{dashboard?.summary?.total || 0}</p>
        </div>
        <div className="card p-4">
          <p className="text-[11px] text-neutral-500 mb-1">Confirmed</p>
          <p className="text-[20px] font-bold text-emerald-400">{dashboard?.summary?.confirmed || 0}</p>
        </div>
        <div className="card p-4">
          <p className="text-[11px] text-neutral-500 mb-1">Revoked</p>
          <p className="text-[20px] font-bold text-red-400">{dashboard?.summary?.revoked || 0}</p>
        </div>
        <div className="card p-4 bg-[#141414]">
          <p className="text-[11px] text-neutral-500 mb-1">Blockchain Node</p>
          <div className="flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse" />
            <span className="text-[13px] font-semibold text-white truncate">
              {network?.networkName || 'Hardhat Local'}
            </span>
          </div>
          {gas && <p className="text-[10px] text-neutral-500 mt-1">Gas: {gas.standard || '20 Gwei'}</p>}
        </div>
      </div>

      {/* Revoke Panel */}
      {showRevoke && (
        <div className="card p-5 mb-6 border-red-950/60 bg-red-950/20 animate-in">
          <h3 className="text-[14px] font-semibold text-white mb-4">Revoke Certificate</h3>
          <form onSubmit={handleRevoke} className="space-y-3">
            <div>
              <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Certificate UUID</label>
              <input
                type="text"
                required
                value={revokeUuid}
                onChange={(e) => setRevokeUuid(e.target.value)}
                placeholder="UUID of certificate to revoke"
                className="w-full px-3 py-2.5 rounded-lg form-input text-[13px] font-mono"
              />
            </div>
            <div>
              <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Reason for Revocation</label>
              <textarea
                rows={2}
                required
                value={revokeReason}
                onChange={(e) => setRevokeReason(e.target.value)}
                placeholder="e.g. Administrative error, degree re-issuance, or disciplinary action"
                className="w-full px-3 py-2.5 rounded-lg form-input text-[13px] resize-none"
              />
            </div>
            <button
              type="submit"
              disabled={revoking}
              className="px-4 py-2 rounded-lg bg-red-600 hover:bg-red-500 text-white text-[12px] font-semibold transition-colors disabled:opacity-50"
            >
              {revoking ? 'Revoking…' : 'Confirm Revocation'}
            </button>
          </form>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-5 gap-6">
        {/* Issue Form */}
        <div className="lg:col-span-3 card p-6">
          <h3 className="text-[15px] font-bold text-white mb-4">Issue New Degree / Credential</h3>

          {errorMsg && (
            <div className="mb-4 p-3 rounded-lg bg-red-950/40 border border-red-900/40 text-red-400 text-[12px] leading-relaxed">
              {errorMsg}
            </div>
          )}

          <form onSubmit={handleIssue} className="space-y-3.5">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Student full name</label>
                <input
                  type="text"
                  required
                  value={studentName}
                  onChange={(e) => setStudentName(e.target.value)}
                  placeholder="John Doe"
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                />
              </div>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Grade / CGPA</label>
                <input
                  type="text"
                  required
                  value={grade}
                  onChange={(e) => setGrade(e.target.value)}
                  placeholder="e.g. 9.5 or First Class"
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                />
              </div>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Roll number</label>
                <input
                  type="text"
                  required
                  value={rollNumber}
                  onChange={(e) => setRollNumber(e.target.value)}
                  placeholder="2024CS101"
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px] font-mono"
                />
              </div>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Certification Name</label>
                <input
                  type="text"
                  required
                  value={degree}
                  onChange={(e) => setDegree(e.target.value)}
                  placeholder="Certification Name"
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                />
              </div>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Credential type</label>
                <select
                  value={certificateType}
                  onChange={(e) => setCertificateType(e.target.value)}
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px] bg-[#141414]"
                >
                  <option>Degree</option>
                  <option>Provisional</option>
                  <option>Course Completion</option>
                  <option>Semester Transcript</option>
                </select>
              </div>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Passing year</label>
                <input
                  type="number"
                  required
                  value={passingYear}
                  onChange={(e) => setPassingYear(parseInt(e.target.value) || new Date().getFullYear())}
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px] bg-[#141414] text-neutral-300"
                />
              </div>
            </div>

            <button type="submit" disabled={issuing} className="w-full py-2.5 rounded-lg btn-primary text-[13px] mt-2">
              {issuing ? 'Anchoring to Blockchain…' : 'Issue Credential'}
            </button>
          </form>
        </div>

        {/* Sidebar / Last Issued */}
        <div className="lg:col-span-2 space-y-4">
          {issued ? (
            <div className="card p-5 border-emerald-900/40 bg-emerald-950/10 animate-in">
              <div className="flex items-center justify-between mb-3">
                <span className="text-[12px] font-bold text-emerald-400">Certificate Issued</span>
                <button onClick={() => setIssued(null)} className="text-neutral-500 hover:text-white text-xs">✕</button>
              </div>

              <div className="flex justify-center my-3 p-3 bg-white rounded-xl">
                <QRCodeSVG value={getShareableUrl(issued.uuid)} size={110} level="H" />
              </div>

              <div className="space-y-2 text-[11px] font-mono">
                <div>
                  <span className="text-neutral-500 block">Student</span>
                  <span className="text-white font-sans text-[12px]">{issued.studentName || studentName}</span>
                </div>
                <div>
                  <span className="text-neutral-500 block">Certificate Hash</span>
                  <span className="text-neutral-300 break-all">{issued.certificateHash}</span>
                </div>
                {issued.blockchainTxHash && (
                  <div>
                    <span className="text-neutral-500 block">Blockchain Tx</span>
                    <span className="text-blue-400 break-all">{issued.blockchainTxHash}</span>
                  </div>
                )}
              </div>
            </div>
          ) : (
            <div className="card p-5 space-y-3">
              <h4 className="text-[13px] font-semibold text-white">Cryptographic Verification</h4>
              <p className="text-[12px] text-neutral-400 leading-relaxed">
                When you issue a credential, SCVBT generates a unique cryptographic SHA-256 hash and anchors it directly to the Smart Contract.
              </p>
              <div className="h-px bg-[#1f1f1f]" />
              <p className="text-[11px] text-neutral-500">
                • Auto-generates high-res vector QR code<br />
                • Fully compatible with mobile app verification<br />
                • Immutable tamper-proof blockchain audit trail
              </p>
            </div>
          )}
        </div>
      </div>

      {/* Bulk Upload Panel */}
      <div className="mt-6">
        <button
          onClick={() => { setShowBulk(!showBulk); setBulkValidated(null); setBulkResult(null); setBulkError(null); }}
          className="text-[12px] px-4 py-2 rounded-lg bg-[#141414] border border-[#262626] hover:border-blue-700/50 text-neutral-300 hover:text-white transition-all font-medium"
        >
          {showBulk ? '✕ Close Bulk Upload' : '📂 Bulk Upload CSV / XLSX'}
        </button>

        {showBulk && (
          <div className="mt-3 card p-5 space-y-4 animate-in">
            <div>
              <h3 className="text-[14px] font-bold text-white mb-1">Bulk Certificate Issuance</h3>
              <p className="text-[12px] text-neutral-500">Upload a CSV or XLSX file. Required columns: <span className="font-mono text-neutral-400">studentName, rollNumber, degree, grade, passingYear, certificateType</span></p>
            </div>

            {bulkError && (
              <div className="p-3 rounded-lg bg-red-950/40 border border-red-900/40 text-red-400 text-[12px]">{bulkError}</div>
            )}

            {bulkResult && (
              <div className="p-3 rounded-lg bg-emerald-950/40 border border-emerald-900/40 text-emerald-400 text-[12px]">
                ✓ Batch queued successfully! Batch ID: <span className="font-mono">{bulkResult.batchId || bulkResult.id || 'Processing…'}</span>
              </div>
            )}

            {!bulkValidated ? (
              <div
                className="border-2 border-dashed border-[#2a2a2a] hover:border-blue-700/60 rounded-xl p-8 text-center cursor-pointer transition-colors"
                onClick={() => bulkInputRef.current?.click()}
                onDragOver={(e) => e.preventDefault()}
                onDrop={(e) => { e.preventDefault(); const f = e.dataTransfer.files[0]; if (f) { setBulkFile(f); handleBulkValidate(f); } }}
              >
                <input
                  ref={bulkInputRef}
                  type="file"
                  accept=".csv,.xlsx,.xls"
                  className="hidden"
                  onChange={(e) => { const f = e.target.files?.[0]; if (f) { setBulkFile(f); handleBulkValidate(f); } }}
                />
                {bulkValidating ? (
                  <>
                    <div className="text-[28px] mb-2">⏳</div>
                    <p className="text-[13px] text-neutral-400">Validating file…</p>
                  </>
                ) : (
                  <>
                    <div className="text-[32px] mb-2">📄</div>
                    <p className="text-[13px] text-white font-medium">Drop CSV / XLSX here or click to browse</p>
                    <p className="text-[11px] text-neutral-500 mt-1">{bulkFile ? bulkFile.name : 'No file selected'}</p>
                  </>
                )}
              </div>
            ) : (
              <div className="space-y-3">
                <div className="flex items-center gap-4 text-[12px]">
                  <span className="text-emerald-400 font-semibold">✓ {bulkValidated.validRows ?? bulkValidated.validData?.length ?? 0} valid rows</span>
                  {(bulkValidated.invalidRows ?? 0) > 0 && <span className="text-red-400">✗ {bulkValidated.invalidRows} invalid rows</span>}
                  <span className="text-neutral-500">from {bulkValidated.sourceFileName || bulkFile?.name}</span>
                  <button onClick={() => { setBulkValidated(null); setBulkFile(null); setBulkResult(null); }} className="ml-auto text-[11px] text-neutral-500 hover:text-white underline">Replace file</button>
                </div>

                {/* Preview table */}
                {bulkValidated.validData?.length > 0 && (
                  <div className="overflow-x-auto max-h-52 rounded-lg border border-[#222]">
                    <table className="w-full text-[11px] text-left">
                      <thead className="sticky top-0 bg-[#141414]">
                        <tr className="border-b border-[#222] text-neutral-500 uppercase text-[10px] font-semibold">
                          <th className="py-2 px-3">Name</th>
                          <th className="py-2 px-3">Roll</th>
                          <th className="py-2 px-3">Degree</th>
                          <th className="py-2 px-3">Grade</th>
                          <th className="py-2 px-3">Year</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-[#1c1c1c]">
                        {bulkValidated.validData.slice(0, 10).map((row: any, i: number) => (
                          <tr key={i} className="hover:bg-[#141414]">
                            <td className="py-2 px-3 text-white">{row.studentName}</td>
                            <td className="py-2 px-3 font-mono text-neutral-400">{row.rollNumber}</td>
                            <td className="py-2 px-3 text-neutral-300">{row.degree}</td>
                            <td className="py-2 px-3 text-neutral-400">{row.grade}</td>
                            <td className="py-2 px-3 text-neutral-400">{row.passingYear}</td>
                          </tr>
                        ))}
                        {bulkValidated.validData.length > 10 && (
                          <tr><td colSpan={5} className="py-2 px-3 text-neutral-500 text-center">…and {bulkValidated.validData.length - 10} more rows</td></tr>
                        )}
                      </tbody>
                    </table>
                  </div>
                )}

                <button
                  onClick={handleBulkIssue}
                  disabled={bulkIssuing || !bulkValidated.validData?.length}
                  className="w-full py-2.5 rounded-lg btn-primary text-[13px] font-semibold disabled:opacity-50"
                >
                  {bulkIssuing ? 'Queuing batch…' : `Issue ${bulkValidated.validData?.length ?? 0} Certificates`}
                </button>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Issued Certificates Table */}
      {issuedList.length > 0 && (
        <div className="mt-8 card p-6">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-4">
            <h3 className="text-[15px] font-bold text-white">Recently Issued Credentials</h3>
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Filter by student name, roll number, or UUID…"
              className="px-3.5 py-1.5 rounded-lg form-input text-[12px] w-full sm:w-64"
            />
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-[12px]">
              <thead>
                <tr className="border-b border-[#222] text-neutral-500 font-semibold uppercase text-[10px]">
                  <th className="py-2.5 px-3">Student</th>
                  <th className="py-2.5 px-3">Roll No.</th>
                  <th className="py-2.5 px-3">Degree</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#1c1c1c]">
                {filteredIssued.map((item) => (
                  <tr key={item.uuid || item.id} className="hover:bg-[#141414] transition-colors">
                    <td className="py-3 px-3 font-medium text-white">{item.studentName || item.student_name}</td>
                    <td className="py-3 px-3 font-mono text-neutral-400">{item.rollNumber || item.roll_number}</td>
                    <td className="py-3 px-3 text-neutral-300">{item.degree}</td>
                    <td className="py-3 px-3">
                      <span className={`badge ${item.status === 'CONFIRMED' ? 'badge-green' :
                        item.status === 'REVOKED' ? 'badge-red' : 'badge-yellow'
                        }`}>
                        {item.status || 'Active'}
                      </span>
                    </td>
                    <td className="py-3 px-3 text-right">
                      <button
                        onClick={() => setSelectedCert(item)}
                        className="text-[11px] text-blue-400 hover:text-blue-300 font-medium"
                      >
                        View QR & Details →
                      </button>
                      <ViewCertificateButton
                        variant="small"
                        className="ml-2"
                        onClick={() => setShowDesignedCert(enrichCert(item))}
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Detail Modal */}
      {selectedCert && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm animate-in fade-in duration-200">
          <div className="w-full max-w-md bg-[#121212] border border-[#262626] rounded-2xl p-6 shadow-2xl space-y-5 text-neutral-200">
            <div className="flex items-center justify-between border-b border-[#262626] pb-3">
              <div>
                <h3 className="text-[16px] font-bold text-white">{selectedCert.studentName || selectedCert.student_name}</h3>
                <p className="text-[12px] text-neutral-400">{selectedCert.degree} · Roll: {selectedCert.rollNumber || selectedCert.roll_number}</p>
              </div>
              <button onClick={() => setSelectedCert(null)} className="text-neutral-400 hover:text-white text-lg p-1">✕</button>
            </div>

            <div className="flex flex-col items-center justify-center p-5 bg-white rounded-2xl">
              <QRCodeSVG value={getShareableUrl(selectedCert.uuid)} size={180} level="H" />
              <p className="text-[11px] font-mono text-neutral-600 mt-3 text-center truncate max-w-full">
                UUID: {selectedCert.uuid}
              </p>
            </div>

            <div className="p-4 bg-[#181818] rounded-xl border border-[#262626] space-y-2 text-[12px]">
              <div>
                <span className="text-neutral-500 block text-[11px]">Certificate Hash</span>
                <span className="font-mono text-neutral-300 break-all text-[11px]">{selectedCert.certificateHash || selectedCert.certificate_hash}</span>
              </div>
              {selectedCert.blockchainTxHash && (
                <div>
                  <span className="text-neutral-500 block text-[11px]">Tx Hash</span>
                  <span className="font-mono text-blue-400 break-all text-[11px]">{selectedCert.blockchainTxHash}</span>
                </div>
              )}
            </div>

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
                Close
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
