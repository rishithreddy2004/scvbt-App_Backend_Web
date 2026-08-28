import React, { useState } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { api, getShareableUrl, type VerificationResult } from '../services/api';
import { CertificateView, ViewCertificateButton } from './CertificateView';

export const VerificationSection: React.FC = () => {
  const searchParams = new URLSearchParams(window.location.search);
  const initialUuid = searchParams.get('uuid') || '';

  const [mode, setMode] = useState<'hash' | 'roll' | 'uuid'>(initialUuid ? 'uuid' : 'hash');
  const [hashInput, setHashInput] = useState('');
  const [rollInput, setRollInput] = useState('');
  const [instInput, setInstInput] = useState('');
  const [uuidInput, setUuidInput] = useState(initialUuid);

  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<VerificationResult | null>(null);
  const [rollResults, setRollResults] = useState<VerificationResult[] | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);
  const [showDesignedCert, setShowDesignedCert] = useState<boolean>(false);

  React.useEffect(() => {
    if (initialUuid) {
      handleVerifyUuid(null);
    }
  }, []);

  // Flatten backend responses into the flat shape the UI expects
  const normalizeResult = (raw: any): VerificationResult => {
    // hash/uuid endpoints return { verificationStatus, certificate: {...} }
    const cert = raw.certificate || raw;
    const uni = cert.university;
    return {
      verified: (raw.verificationStatus || cert.verificationStatus) === 'VALID',
      certificateHash: cert.certificateHash || cert.certificate_hash,
      uuid: cert.uuid || cert.id,
      studentName: cert.studentName || cert.student_name,
      rollNumber: cert.rollNumber || cert.roll_number,
      degree: cert.degree,
      institutionName: (typeof uni === 'object' && uni !== null) ? uni.name : (cert.institutionName || cert.university_name || uni),
      issueDate: cert.issuedAt || cert.issued_at || cert.issueDate,
      status: cert.status,
      blockchainTxHash: cert.transactionHash || cert.transaction_hash || cert.blockchainTxHash,
      blockNumber: cert.blockNumber || cert.block_number,
      revoked: cert.status === 'REVOKED',
      revocationReason: cert.revocationReason || cert.revocation_reason,
      grade: cert.grade,
      passingYear: cert.passingYear || cert.passing_year,
      certificateType: cert.certificateType || cert.certificate_type,
    };
  };

  const handleVerifyHash = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!hashInput.trim()) return;
    setLoading(true); setErrorMsg(null); setResult(null); setRollResults(null);
    const res = await api.verifyHash(hashInput.trim());
    setLoading(false);
    if (res.success && res.data) setResult(normalizeResult(res.data));
    else setErrorMsg(res.error?.message || 'No certificate found for this hash.');
  };

  const handleVerifyRoll = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!rollInput.trim()) return;
    setLoading(true); setErrorMsg(null); setResult(null); setRollResults(null);
    const res = await api.verifyRoll(rollInput.trim(), instInput.trim() || undefined);
    setLoading(false);
    if (res.success && res.data && res.data.items && res.data.items.length > 0) setRollResults(res.data.items.map(normalizeResult));
    else setErrorMsg(res.error?.message || 'No certificates found.');
  };

  const handleVerifyUuid = async (e: React.FormEvent | null) => {
    if (e) e.preventDefault();
    if (!uuidInput.trim()) return;
    setLoading(true); setErrorMsg(null); setResult(null); setRollResults(null);
    const res = await api.verifyUuid(uuidInput.trim());
    setLoading(false);
    if (res.success && res.data) setResult(normalizeResult(res.data));
    else setErrorMsg(res.error?.message || 'Certificate not found.');
  };

  const copyText = (text: string) => {
    navigator.clipboard.writeText(text);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const verifyUrl = result?.uuid ? getShareableUrl(result.uuid) : '';

  return (
    <div className="max-w-2xl mx-auto px-5 py-12 sm:py-20">
      {/* Header */}
      <div className="mb-8">
        <h1 className="text-[22px] font-bold text-white mb-1">Verify a credential</h1>
        <p className="text-[13px] text-neutral-500">
          Look up any certificate by its hash, student roll number, or unique ID.
        </p>
      </div>

      {/* Mode tabs */}
      <div className="flex gap-1 p-1 bg-[#141414] rounded-lg border border-[#1f1f1f] mb-6">
        {(['hash', 'roll', 'uuid'] as const).map((m) => (
          <button
            key={m}
            onClick={() => { setMode(m); setErrorMsg(null); setResult(null); setRollResults(null); }}
            className={`flex-1 py-2 text-[12px] font-semibold rounded-md transition-all ${
              mode === m ? 'bg-[#1f1f1f] text-white shadow-sm' : 'text-neutral-500 hover:text-neutral-300'
            }`}
          >
            {m === 'hash' ? 'Certificate Hash' : m === 'roll' ? 'Roll Number' : 'Certificate ID'}
          </button>
        ))}
      </div>

      {/* Search forms */}
      {mode === 'hash' && (
        <form onSubmit={handleVerifyHash} className="space-y-3">
          <input
            type="text"
            value={hashInput}
            onChange={(e) => setHashInput(e.target.value)}
            placeholder="0x followed by 64 hex characters"
            className="w-full px-3 py-2.5 rounded-lg form-input text-[13px] font-mono"
          />
          <button type="submit" disabled={loading || !hashInput.trim()} className="w-full py-2.5 rounded-lg btn-primary text-[13px]">
            {loading ? 'Searching…' : 'Verify'}
          </button>
        </form>
      )}

      {mode === 'roll' && (
        <form onSubmit={handleVerifyRoll} className="space-y-3">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <input type="text" value={rollInput} onChange={(e) => setRollInput(e.target.value)}
              placeholder="Roll number" className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]" />
            <input type="text" value={instInput} onChange={(e) => setInstInput(e.target.value)}
              placeholder="Institution (optional)" className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]" />
          </div>
          <button type="submit" disabled={loading || !rollInput.trim()} className="w-full py-2.5 rounded-lg btn-primary text-[13px]">
            {loading ? 'Searching…' : 'Find certificates'}
          </button>
        </form>
      )}

      {mode === 'uuid' && (
        <form onSubmit={handleVerifyUuid} className="space-y-3">
          <input type="text" value={uuidInput} onChange={(e) => setUuidInput(e.target.value)}
            placeholder="Certificate UUID" className="w-full px-3 py-2.5 rounded-lg form-input text-[13px] font-mono" />
          <button type="submit" disabled={loading || !uuidInput.trim()} className="w-full py-2.5 rounded-lg btn-primary text-[13px]">
            {loading ? 'Searching…' : 'Verify'}
          </button>
        </form>
      )}

      {/* Error */}
      {errorMsg && (
        <div className="mt-6 p-3.5 rounded-lg bg-red-950/40 border border-red-900/40 text-red-400 text-[12px] animate-in">
          {errorMsg}
        </div>
      )}

      {/* Result */}
      {result && (
        <div className="mt-8 card p-6 space-y-5 animate-in">
          {/* Status bar */}
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-[15px] font-semibold text-white">{result.studentName || 'Certificate'}</h2>
              <p className="text-[12px] text-neutral-500 mt-0.5">{result.institutionName}</p>
            </div>
            <span className={`badge ${
              result.status === 'CONFIRMED' && !result.revoked ? 'badge-green' :
              result.status === 'REVOKED' || result.revoked ? 'badge-red' : 'badge-yellow'
            }`}>
              {result.revoked ? 'Revoked' : result.status === 'CONFIRMED' ? 'Verified' : result.status || 'Pending'}
            </span>
          </div>

          <div className="h-px bg-[#1f1f1f]" />

          {/* Details */}
          <div className="grid grid-cols-2 gap-4">
            <div>
              <p className="text-[11px] text-neutral-500 mb-0.5">Roll Number</p>
              <p className="text-[13px] text-white font-mono">{result.rollNumber || '—'}</p>
            </div>
            <div>
              <p className="text-[11px] text-neutral-500 mb-0.5">Degree</p>
              <p className="text-[13px] text-white">{result.degree || '—'}</p>
            </div>
            <div>
              <p className="text-[11px] text-neutral-500 mb-0.5">Issue Date</p>
              <p className="text-[13px] text-white">{result.issueDate || '—'}</p>
            </div>
            {result.blockNumber && (
              <div>
                <p className="text-[11px] text-neutral-500 mb-0.5">Block</p>
                <p className="text-[13px] text-white font-mono">#{result.blockNumber}</p>
              </div>
            )}
          </div>

          {/* Hash */}
          <div className="p-3 rounded-lg bg-[#0f0f0f] border border-[#1a1a1a]">
            <div className="flex items-center justify-between mb-1">
              <p className="text-[11px] text-neutral-500">Certificate Hash</p>
              {result.certificateHash && (
                <button onClick={() => copyText(result.certificateHash!)}
                  className="text-[11px] text-neutral-500 hover:text-white transition-colors">
                  {copied ? 'Copied' : 'Copy'}
                </button>
              )}
            </div>
            <p className="text-[11px] font-mono text-neutral-300 break-all leading-relaxed">
              {result.certificateHash || '—'}
            </p>
          </div>

          {result.blockchainTxHash && (
            <div className="p-3 rounded-lg bg-[#0f0f0f] border border-[#1a1a1a]">
              <p className="text-[11px] text-neutral-500 mb-1">Transaction Hash</p>
              <p className="text-[11px] font-mono text-neutral-300 break-all leading-relaxed">
                {result.blockchainTxHash}
              </p>
            </div>
          )}

          {/* QR */}
          {result.uuid && (
            <div className="flex items-center gap-4 pt-2">
              <div className="p-2.5 bg-white rounded-lg shrink-0">
                <QRCodeSVG value={verifyUrl} size={72} level="M" />
              </div>
              <div className="min-w-0 flex-1">
                <p className="text-[12px] text-neutral-400 mb-1.5">Share this verification</p>
                <div className="flex items-center gap-2">
                  <p className="text-[11px] font-mono text-neutral-500 truncate">{verifyUrl}</p>
                  <button onClick={() => copyText(verifyUrl)}
                    className="text-[11px] text-blue-400 hover:text-blue-300 shrink-0 transition-colors">
                    {copied ? 'Copied' : 'Copy'}
                  </button>
                </div>
              </div>
            </div>
          )}

          <div className="pt-4 border-t border-[#1f1f1f]">
            <ViewCertificateButton
              variant="primary"
              className="w-full justify-center"
              onClick={() => setShowDesignedCert(true)}
            />
          </div>

          {/* Revocation */}
          {result.revoked && result.revocationReason && (
            <div className="p-3 rounded-lg bg-red-950/30 border border-red-900/30 text-[12px] text-red-400">
              <span className="font-semibold">Revoked: </span>{result.revocationReason}
            </div>
          )}
        </div>
      )}

      {/* Roll results */}
      {rollResults && rollResults.length > 0 && (
        <div className="mt-8 space-y-3 animate-in">
          <p className="text-[12px] text-neutral-500">{rollResults.length} certificate{rollResults.length > 1 ? 's' : ''} found</p>
          {rollResults.map((item, i) => (
            <button key={i} onClick={() => setResult(item)}
              className="w-full text-left card card-hover p-4 flex items-center justify-between">
              <div>
                <p className="text-[13px] font-medium text-white">{item.degree}</p>
                <p className="text-[11px] text-neutral-500 mt-0.5">{item.institutionName} · {item.issueDate}</p>
              </div>
              <span className="text-[11px] text-neutral-500">View →</span>
            </button>
          ))}
        </div>
      )}

      {showDesignedCert && result && (
        <CertificateView
          certificate={result}
          onClose={() => setShowDesignedCert(false)}
        />
      )}
    </div>
  );
};
