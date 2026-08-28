import React, { useState } from 'react';
import { api } from '../services/api';

interface AuthScreenProps {
  onLoginSuccess: (role: 'STUDENT' | 'UNIVERSITY', name?: string, email?: string) => void;
  onGoToVerify: () => void;
}

export const AuthScreen: React.FC<AuthScreenProps> = ({ onLoginSuccess, onGoToVerify }) => {
  const [role, setRole] = useState<'STUDENT' | 'UNIVERSITY'>('STUDENT');
  const [mode, setMode] = useState<'login' | 'register' | 'otp'>('login');

  // Input states
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [rollNumber, setRollNumber] = useState('');
  const [degree, setDegree] = useState('');
  const [institutionName, setInstitutionName] = useState('');
  const [institutionCode, setInstitutionCode] = useState('');
  const [location, setLocation] = useState('');

  // OTP state
  const [otp, setOtp] = useState('');
  const [pendingEmail, setPendingEmail] = useState('');

  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setErrorMsg(null);
    setSuccessMsg(null);

    const res = await api.login({ email, password, role });
    setLoading(false);

    if (res.success && res.data?.user) {
      const u = res.data.user;
      onLoginSuccess(u.role, u.fullName || u.name || u.institutionName, u.email || email);
    } else {
      const errDetail = res.error?.fields
        ? Object.values(res.error.fields).join(' ')
        : (res.error?.message || 'Invalid email or password.');
      
      if (errDetail.includes('Verify your email')) {
        setPendingEmail(email);
        setMode('otp');
        setErrorMsg('Please enter the 6-digit verification code sent to your email.');
      } else {
        setErrorMsg(errDetail);
      }
    }
  };

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setErrorMsg(null);
    setSuccessMsg(null);

    const payload = role === 'STUDENT'
      ? {
          email,
          password,
          confirmPassword: password,
          role: 'STUDENT',
          fullName: name,
          rollNumber,
          degree,
        }
      : {
          email,
          password,
          confirmPassword: password,
          role: 'UNIVERSITY',
          fullName: institutionName,
          institutionName,
          institutionCode,
          location,
        };

    const res = await api.register(payload);
    setLoading(false);

    if (res.success) {
      setPendingEmail(email);
      setMode('otp');
      setSuccessMsg('Account registered! Enter the 6-digit verification code sent to your email.');
    } else {
      const errDetail = res.error?.fields
        ? Object.values(res.error.fields).join(' ')
        : (res.error?.message || res.message || 'Registration failed. Please check your details.');
      setErrorMsg(errDetail);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setErrorMsg(null);
    setSuccessMsg(null);

    const res = await api.verifyOtp(pendingEmail, otp);
    setLoading(false);

    if (res.success) {
      setMode('login');
      setEmail(pendingEmail);
      setSuccessMsg('Email verified successfully! You can now sign in.');
    } else {
      const errDetail = res.error?.fields
        ? Object.values(res.error.fields).join(' ')
        : (res.error?.message || 'Verification failed. Invalid or expired code.');
      setErrorMsg(errDetail);
    }
  };

  return (
    <div className="max-w-sm mx-auto px-5 py-16 sm:py-24">
      {/* Header */}
      <div className="mb-8">
        <h1 className="text-[22px] font-bold text-white mb-1">
          {mode === 'login' ? 'Welcome back' : mode === 'register' ? 'Create your account' : 'Verify Email OTP'}
        </h1>
        <p className="text-[13px] text-neutral-500">
          {mode === 'login'
            ? 'Sign in to access your credential dashboard.'
            : mode === 'register'
            ? `Set up your ${role === 'STUDENT' ? 'student' : 'institution'} account.`
            : `Verification code sent to ${pendingEmail}`
          }
        </p>
      </div>

      {/* Role Toggle (Only shown during login / register) */}
      {mode !== 'otp' && (
        <div className="flex gap-1 p-1 bg-[#141414] rounded-lg border border-[#1f1f1f] mb-6">
          <button
            type="button"
            onClick={() => { setRole('STUDENT'); setErrorMsg(null); setSuccessMsg(null); }}
            className={`flex-1 py-2 text-[12px] font-semibold rounded-md transition-all ${
              role === 'STUDENT'
                ? 'bg-[#1f1f1f] text-white shadow-sm'
                : 'text-neutral-500 hover:text-neutral-300'
            }`}
          >
            Student
          </button>
          <button
            type="button"
            onClick={() => { setRole('UNIVERSITY'); setErrorMsg(null); setSuccessMsg(null); }}
            className={`flex-1 py-2 text-[12px] font-semibold rounded-md transition-all ${
              role === 'UNIVERSITY'
                ? 'bg-[#1f1f1f] text-white shadow-sm'
                : 'text-neutral-500 hover:text-neutral-300'
            }`}
          >
            University
          </button>
        </div>
      )}

      {/* Alerts */}
      {errorMsg && (
        <div className="mb-4 p-3 rounded-lg bg-red-950/50 border border-red-900/50 text-red-400 text-[12px] leading-relaxed">
          {errorMsg}
        </div>
      )}

      {successMsg && (
        <div className="mb-4 p-3 rounded-lg bg-emerald-950/50 border border-emerald-900/50 text-emerald-400 text-[12px] leading-relaxed">
          {successMsg}
        </div>
      )}

      {/* Login Form */}
      {mode === 'login' && (
        <form onSubmit={handleLogin} className="space-y-4">
          <div>
            <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Email address</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder={role === 'STUDENT' ? 'you@university.edu' : 'admin@institution.edu'}
              className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
            />
          </div>

          <div>
            <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Password</label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter your password"
              className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-2.5 rounded-lg btn-primary text-[13px]"
          >
            {loading ? 'Signing in…' : 'Sign in'}
          </button>
        </form>
      )}

      {/* Registration Form */}
      {mode === 'register' && (
        <form onSubmit={handleRegister} className="space-y-3.5">
          {role === 'STUDENT' ? (
            <>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Full name</label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="John Doe"
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                />
              </div>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Email</label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@university.edu"
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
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
                  <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Degree</label>
                  <input
                    type="text"
                    required
                    value={degree}
                    onChange={(e) => setDegree(e.target.value)}
                    placeholder="B.Tech CS"
                    className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                  />
                </div>
              </div>
            </>
          ) : (
            <>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Institution name</label>
                <input
                  type="text"
                  required
                  value={institutionName}
                  onChange={(e) => setInstitutionName(e.target.value)}
                  placeholder="SIMATS University"
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Code</label>
                  <input
                    type="text"
                    value={institutionCode}
                    onChange={(e) => setInstitutionCode(e.target.value)}
                    placeholder="SIMATS-01"
                    className="w-full px-3 py-2.5 rounded-lg form-input text-[13px] font-mono"
                  />
                </div>
                <div>
                  <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Location</label>
                  <input
                    type="text"
                    value={location}
                    onChange={(e) => setLocation(e.target.value)}
                    placeholder="Chennai"
                    className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                  />
                </div>
              </div>
              <div>
                <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Official email</label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="registrar@institution.edu"
                  className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
                />
              </div>
            </>
          )}

          <div>
            <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">Password</label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Min. 8 characters"
              className="w-full px-3 py-2.5 rounded-lg form-input text-[13px]"
            />
          </div>

          <button type="submit" disabled={loading} className="w-full py-2.5 rounded-lg btn-primary text-[13px]">
            {loading ? 'Creating account…' : 'Create account'}
          </button>
        </form>
      )}

      {/* OTP Form */}
      {mode === 'otp' && (
        <form onSubmit={handleVerifyOtp} className="space-y-4">
          <div>
            <label className="block text-[12px] font-medium text-neutral-400 mb-1.5">6-Digit OTP Code</label>
            <input
              type="text"
              required
              maxLength={6}
              value={otp}
              onChange={(e) => setOtp(e.target.value)}
              placeholder="123456"
              className="w-full px-3 py-2.5 rounded-lg form-input text-[16px] font-mono tracking-widest text-center"
            />
          </div>

          <button type="submit" disabled={loading} className="w-full py-2.5 rounded-lg btn-primary text-[13px]">
            {loading ? 'Verifying OTP…' : 'Verify Email Code'}
          </button>

          <button
            type="button"
            onClick={() => { setMode('login'); setErrorMsg(null); setSuccessMsg(null); }}
            className="w-full text-center text-[12px] text-neutral-500 hover:text-white transition-colors"
          >
            ← Back to Sign In
          </button>
        </form>
      )}

      {/* Mode Toggle */}
      {mode !== 'otp' && (
        <div className="mt-6 text-center">
          <button
            type="button"
            onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setErrorMsg(null); setSuccessMsg(null); }}
            className="text-[12px] text-neutral-500 hover:text-white transition-colors"
          >
            {mode === 'login' ? "Don't have an account? Create one" : 'Already have an account? Sign in'}
          </button>
        </div>
      )}

      {/* Verify link */}
      <div className="mt-4 pt-4 border-t border-[#1a1a1a] text-center">
        <button
          type="button"
          onClick={onGoToVerify}
          className="text-[12px] text-neutral-500 hover:text-blue-400 transition-colors"
        >
          Verify a credential without signing in →
        </button>
      </div>
    </div>
  );
};
