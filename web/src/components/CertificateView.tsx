import React, { useRef, useState, useEffect } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { getShareableUrl } from '../services/api';

interface CertificateData {
  studentName?: string;
  degree?: string;
  rollNumber?: string;
  institutionName?: string;
  grade?: string;
  passingYear?: string | number;
  issueDate?: string;
  certificateHash?: string;
  blockchainTxHash?: string;
  uuid?: string;
  status?: string;
  certificateType?: string;
}

interface CertificateViewProps {
  certificate: CertificateData;
  onClose: () => void;
}

export const CertificateView: React.FC<CertificateViewProps> = ({ certificate, onClose }) => {
  const certRef = useRef<HTMLDivElement>(null);
  const [downloading, setDownloading] = useState(false);
  const [scale, setScale] = useState(1);

  useEffect(() => {
    const updateScale = () => {
      const maxWidth = window.innerWidth - 64; 
      const maxHeight = window.innerHeight - 100;
      const scaleX = maxWidth / 1120;
      const scaleY = maxHeight / 790;
      setScale(Math.min(scaleX, scaleY, 1));
    };
    updateScale();
    window.addEventListener('resize', updateScale);
    return () => window.removeEventListener('resize', updateScale);
  }, []);

  const c = certificate as any;
  const studentName = c.studentName || c.student_name || 'Student';
  const rawDegree = c.degree || 'Certificate';
  const degree = rawDegree.split(' ').map((w: string) => w.charAt(0).toUpperCase() + w.slice(1)).join(' ');
  let institution = 'University';
  if (c.institutionName) institution = c.institutionName;
  else if (c.university_name) institution = c.university_name;
  else if (c.universityName) institution = c.universityName;
  else if (c.issuer) institution = c.issuer;
  else if (c.university) {
    institution = typeof c.university === 'string' ? c.university : (c.university.name || c.university.fullName || c.university.full_name || 'University');
  }
  const rollNumber = c.rollNumber || c.roll_number || '';
  const grade = c.grade || '';
  const passingYear = c.passingYear || c.passing_year || '';
  const issueDate = c.issueDate || c.issuedAt || c.issued_at || '';
  const certHash = c.certificateHash || c.certificate_hash || '';
  const uuid = c.uuid || c.id || '';
  const rawCertType = c.certificateType || 'Degree';
  const cleanCertType = rawCertType.replace(/ certificate$/i, '').replace(/ certificate/i, '').trim();
  const certType = (cleanCertType || 'Degree').charAt(0).toUpperCase() + (cleanCertType || 'Degree').slice(1);
  const verifyUrl = uuid ? getShareableUrl(uuid) : '';

  const formattedDate = (() => {
    if (!issueDate) return new Date().toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric' });
    try {
      return new Date(issueDate).toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric' });
    } catch {
      return issueDate;
    }
  })();

  const handleDownloadPdf = async () => {
    if (!certRef.current) return;
    setDownloading(true);
    try {
      const html2canvas = (await import('html2canvas-pro')).default;
      const { jsPDF } = await import('jspdf');

      const canvas = await html2canvas(certRef.current, {
        scale: 2,
        useCORS: true,
        backgroundColor: '#FFFDF5',
        logging: false,
      });

      const imgData = canvas.toDataURL('image/png');
      const pdf = new jsPDF({
        orientation: 'landscape',
        unit: 'mm',
        format: 'a4',
      });

      const pdfWidth = pdf.internal.pageSize.getWidth();
      const pdfHeight = pdf.internal.pageSize.getHeight();

      pdf.addImage(imgData, 'PNG', 0, 0, pdfWidth, pdfHeight);
      pdf.save(`SCVBT-Certificate-${studentName.replace(/\s+/g, '-')}.pdf`);
    } catch (err) {
      console.error('PDF generation error:', err);
    }
    setDownloading(false);
  };

  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center p-4 bg-black/90 backdrop-blur-md" onClick={onClose}>
      <div className="w-full max-w-5xl" onClick={(e) => e.stopPropagation()}>
        {/* Controls */}
        <div className="flex items-center justify-between mb-4 px-2">
          <h2 className="text-white text-[15px] font-semibold">Certificate Preview</h2>
          <div className="flex items-center gap-3">
            <button
              onClick={handleDownloadPdf}
              disabled={downloading}
              className="flex items-center gap-2 px-4 py-2 bg-blue-600 hover:bg-blue-500 text-white text-[13px] font-semibold rounded-lg transition-colors disabled:opacity-50"
            >
              <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 10v6m0 0l-3-3m3 3l3-3m2 8H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
              </svg>
              {downloading ? 'Generating…' : 'Download PDF'}
            </button>
            <button
              onClick={onClose}
              className="p-2 text-neutral-400 hover:text-white hover:bg-white/10 rounded-lg transition-colors"
            >
              <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
              </svg>
            </button>
          </div>
        </div>

        {/* Certificate */}
        <div className="flex items-center justify-center">
          <div 
            style={{ 
              width: 1120 * scale, 
              height: 790 * scale,
              overflow: 'hidden',
              borderRadius: '0.75rem',
              boxShadow: '0 25px 50px -12px rgba(0, 0, 0, 0.25)',
              margin: '0 auto'
            }}
          >
            <div style={{ transform: `scale(${scale})`, transformOrigin: 'top left', width: '1120px', height: '790px' }}>
              <div
                ref={certRef}
                style={{
                  width: '1120px',
                  height: '790px',
                  background: 'linear-gradient(135deg, #FFFDF5 0%, #FFF9E6 50%, #FFFDF5 100%)',
                  position: 'relative',
                  fontFamily: '"Georgia", "Times New Roman", serif',
                  overflow: 'hidden',
                }}
              >
            {/* Outer ornate border */}
            <div
              style={{
                position: 'absolute',
                inset: '12px',
                border: '3px solid #B8860B',
                borderRadius: '4px',
              }}
            />
            <div
              style={{
                position: 'absolute',
                inset: '18px',
                border: '1px solid #DAA520',
                borderRadius: '2px',
              }}
            />
            <div
              style={{
                position: 'absolute',
                inset: '22px',
                border: '1px solid #DAA520',
                borderRadius: '2px',
              }}
            />

            {/* Corner ornaments */}
            {['top-left', 'top-right', 'bottom-left', 'bottom-right'].map((corner) => {
              const isTop = corner.includes('top');
              const isLeft = corner.includes('left');
              return (
                <div
                  key={corner}
                  style={{
                    position: 'absolute',
                    top: isTop ? '8px' : 'auto',
                    bottom: !isTop ? '8px' : 'auto',
                    left: isLeft ? '8px' : 'auto',
                    right: !isLeft ? '8px' : 'auto',
                    width: '50px',
                    height: '50px',
                    borderTop: isTop ? '4px solid #B8860B' : 'none',
                    borderBottom: !isTop ? '4px solid #B8860B' : 'none',
                    borderLeft: isLeft ? '4px solid #B8860B' : 'none',
                    borderRight: !isLeft ? '4px solid #B8860B' : 'none',
                    borderRadius: '4px',
                  }}
                />
              );
            })}

            {/* Content Area */}
            <div
              style={{
                position: 'absolute',
                inset: '35px',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'space-between',
                padding: '20px 40px',
              }}
            >
              {/* Top Section: Blockchain verified badge */}
              <div style={{ textAlign: 'center', width: '100%' }}>
                <div
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    gap: '8px',
                    marginBottom: '4px',
                  }}
                >
                  <div
                    style={{
                      width: '8px',
                      height: '8px',
                      borderRadius: '50%',
                      background: '#22c55e',
                      boxShadow: '0 0 6px rgba(34,197,94,0.5)',
                    }}
                  />
                  <span
                    style={{
                      fontSize: '10px',
                      letterSpacing: '3px',
                      textTransform: 'uppercase',
                      color: '#6B7280',
                      fontFamily: '"Inter", "Segoe UI", sans-serif',
                    }}
                  >
                    Blockchain Verified · SCVBT Ledger
                  </span>
                </div>
              </div>

              {/* University Seal / Emblem */}
              <div style={{ textAlign: 'center', marginTop: '6px' }}>
                <div
                  style={{
                    width: '72px',
                    height: '72px',
                    margin: '0 auto 10px',
                    borderRadius: '50%',
                    border: '3px solid #B8860B',
                    background: 'linear-gradient(135deg, #1a365d 0%, #1e3a5f 100%)',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    boxShadow: '0 4px 12px rgba(0,0,0,0.15), inset 0 1px 2px rgba(255,255,255,0.1)',
                  }}
                >
                  <svg width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="#DAA520" strokeWidth="1.5">
                    <path strokeLinecap="round" strokeLinejoin="round" d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
                  </svg>
                </div>
                <p
                  style={{
                    fontSize: '14px',
                    fontWeight: 700,
                    letterSpacing: '4px',
                    textTransform: 'uppercase',
                    color: '#1a365d',
                    margin: '0',
                  }}
                >
                  {institution}
                </p>
              </div>

              {/* Certificate Title */}
              <div style={{ textAlign: 'center', marginTop: '8px' }}>
                <h1
                  style={{
                    fontSize: '36px',
                    fontWeight: 400,
                    color: '#1a365d',
                    margin: '0 0 4px',
                    letterSpacing: '2px',
                    fontFamily: '"Georgia", serif',
                  }}
                >
                  Certificate
                </h1>
                <p
                  style={{
                    fontSize: '13px',
                    color: '#6B7280',
                    letterSpacing: '3px',
                    textTransform: 'uppercase',
                    margin: '0',
                  }}
                >
                  OF {certType.toUpperCase()} COMPLETION
                </p>
              </div>

              {/* Conferral text */}
              <div style={{ textAlign: 'center', maxWidth: '680px' }}>
                <p style={{ fontSize: '14px', color: '#4B5563', margin: '0 0 6px', lineHeight: '1.6' }}>
                  This is to certify that
                </p>
                <h2
                  style={{
                    fontSize: '32px',
                    fontWeight: 400,
                    fontStyle: 'italic',
                    color: '#1a365d',
                    margin: '0 0 8px',
                    borderBottom: '2px solid #DAA520',
                    paddingBottom: '6px',
                    display: 'inline-block',
                    fontFamily: '"Georgia", serif',
                  }}
                >
                  {studentName}
                </h2>
                <p style={{ fontSize: '14px', color: '#4B5563', lineHeight: '1.8', margin: '0' }}>
                  has successfully completed the requirements for the
                </p>
                <p
                  style={{
                    fontSize: '20px',
                    fontWeight: 700,
                    color: '#1a365d',
                    margin: '4px 0',
                    letterSpacing: '1px',
                  }}
                >
                  {degree}
                </p>
                {grade && (
                  <p style={{ fontSize: '13px', color: '#6B7280', margin: '2px 0' }}>
                    with Grade / CGPA: <strong style={{ color: '#1a365d' }}>{grade}</strong>
                    {passingYear ? ` · Class of ${passingYear}` : ''}
                  </p>
                )}
              </div>

              {/* Details Grid + QR */}
              <div
                style={{
                  display: 'flex',
                  alignItems: 'flex-end',
                  justifyContent: 'space-between',
                  width: '100%',
                  marginTop: '10px',
                  paddingTop: '12px',
                  borderTop: '1px solid #E5DFC5',
                }}
              >
                {/* Left: Details */}
                <div
                  style={{
                    fontSize: '11px',
                    color: '#6B7280',
                    lineHeight: '1.8',
                    fontFamily: '"Inter", "Segoe UI", sans-serif',
                  }}
                >
                  {rollNumber && (
                    <p style={{ margin: '0' }}>
                      Roll No: <span style={{ color: '#1F2937', fontWeight: 600 }}>{rollNumber}</span>
                    </p>
                  )}
                  <p style={{ margin: '0' }}>
                    Date: <span style={{ color: '#1F2937', fontWeight: 600 }}>{formattedDate}</span>
                  </p>
                  {certHash && (
                    <p style={{ margin: '0', maxWidth: '400px' }}>
                      Hash:{' '}
                      <span
                        style={{
                          fontFamily: 'monospace',
                          fontSize: '9px',
                          color: '#6B7280',
                          wordBreak: 'break-all',
                        }}
                      >
                        {certHash}
                      </span>
                    </p>
                  )}
                </div>

                {/* Center: Signature */}
                <div style={{ textAlign: 'center', minWidth: '180px' }}>
                  <div
                    style={{
                      fontFamily: '"Brush Script MT", "Lucida Handwriting", cursive',
                      fontSize: '28px',
                      color: '#1a365d',
                      marginBottom: '8px',
                      transform: 'rotate(-5deg)',
                    }}
                  >
                    {institution}
                  </div>
                  <div
                    style={{
                      borderTop: '2px solid #1a365d',
                      width: '160px',
                      margin: '0 auto 4px',
                    }}
                  />
                  <p
                    style={{
                      fontSize: '11px',
                      color: '#4B5563',
                      margin: '0',
                      fontWeight: 600,
                    }}
                  >
                    Authorized Signatory
                  </p>
                  <p
                    style={{
                      fontSize: '10px',
                      color: '#9CA3AF',
                      margin: '2px 0 0',
                    }}
                  >
                    {institution}
                  </p>
                </div>

                {/* Right: QR Code */}
                {uuid && (
                  <div style={{ textAlign: 'center' }}>
                    <div
                      style={{
                        padding: '6px',
                        background: 'white',
                        borderRadius: '8px',
                        border: '1px solid #E5DFC5',
                        display: 'inline-block',
                      }}
                    >
                      <QRCodeSVG value={verifyUrl} size={70} level="M" />
                    </div>
                    <p
                      style={{
                        fontSize: '8px',
                        color: '#9CA3AF',
                        margin: '4px 0 0',
                        fontFamily: '"Inter", sans-serif',
                      }}
                    >
                      Scan to verify
                    </p>
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
    </div>
    </div>
  );
};

// Button component for use in other components
export const ViewCertificateButton: React.FC<{
  onClick: () => void;
  variant?: 'primary' | 'outline' | 'small';
  className?: string;
}> = ({ onClick, variant = 'outline', className = '' }) => {
  const base = 'inline-flex items-center gap-1.5 font-medium transition-all';
  const variants = {
    primary:
      'px-4 py-2.5 bg-gradient-to-r from-amber-600 to-yellow-600 hover:from-amber-500 hover:to-yellow-500 text-white rounded-xl text-[12px] shadow-lg shadow-amber-600/20',
    outline:
      'px-3 py-2 bg-[#1a1a1a] hover:bg-[#252525] border border-[#2a2a2a] hover:border-amber-600/40 text-neutral-300 hover:text-amber-300 rounded-xl text-[12px]',
    small:
      'px-2.5 py-1 text-[11px] text-amber-400 hover:text-amber-300 bg-amber-950/20 hover:bg-amber-950/40 border border-amber-800/30 rounded-lg',
  };

  return (
    <button onClick={onClick} className={`${base} ${variants[variant]} ${className}`}>
      <svg className="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeWidth={2}
          d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z"
        />
      </svg>
      View Certificate
    </button>
  );
};
