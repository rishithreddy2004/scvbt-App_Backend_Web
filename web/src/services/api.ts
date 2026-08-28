// SCVBT Web API Service Client

const getBaseUrl = (): string => {
  if (import.meta.env.VITE_API_URL) {
    return import.meta.env.VITE_API_URL;
  }
  // When accessed directly without dev proxy, auto-point to backend port 8080 on current IP
  if (typeof window !== 'undefined' && window.location.port !== '3000' && window.location.port !== '3001') {
    const host = window.location.hostname;
    return `http://${host}:8080/api/v1`;
  }
  return '/api/v1';
};

const BASE_URL = getBaseUrl();

declare const __LOCAL_IP__: string;

// Helper to generate shareable URLs that work on both laptop and mobile
export const getShareableUrl = (uuid: string): string => {
  let origin = window.location.origin;
  if (typeof window !== 'undefined' && (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1')) {
    if (typeof __LOCAL_IP__ !== 'undefined' && __LOCAL_IP__ !== 'localhost') {
      origin = `http://${__LOCAL_IP__}:${window.location.port || '3000'}`;
    }
  }
  return `${origin}/?uuid=${uuid}`;
};

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data?: T;
  error?: {
    code: string;
    message: string;
    fields?: Record<string, string>;
  };
}

export interface VerificationResult {
  verified: boolean;
  certificateHash?: string;
  uuid?: string;
  studentName?: string;
  rollNumber?: string;
  degree?: string;
  grade?: string;
  passingYear?: string | number;
  certificateType?: string;
  institutionName?: string;
  issueDate?: string;
  status?: 'CONFIRMED' | 'PENDING' | 'REVOKED';
  blockchainTxHash?: string;
  blockNumber?: number;
  revoked?: boolean;
  revocationReason?: string;
  message?: string;
}

export interface NetworkStatus {
  networkName: string;
  chainId: number;
  rpcUrl: string;
  contractAddress: string;
  currency: string;
  blockExplorer: string;
  confirmationsRequired: number;
}

export interface GasEstimate {
  gasPriceGwei: string;
  estimatedCostEth: string;
  networkStatus: string;
}

export interface BlockInfo {
  number: number;
  hash: string;
  timestamp: number;
  transactionsCount: number;
  gasUsed: string;
}

export interface CertificateItem {
  id: number;
  uuid: string;
  certificateHash: string;
  studentName: string;
  rollNumber: string;
  degree: string;
  institutionName: string;
  issueDate: string;
  status: 'CONFIRMED' | 'PENDING' | 'REVOKED';
  blockchainTxHash?: string;
  blockNumber?: number;
}

export interface UserSession {
  accessToken: string;
  refreshToken?: string;
  expiresIn?: number;
  user: {
    id: string;
    fullName?: string;
    email: string;
    role: 'STUDENT' | 'UNIVERSITY';
    name?: string;
    institutionName?: string;
    rollNumber?: string;
    degree?: string;
  };
}

class ApiClient {
  private token: string | null = null;

  constructor() {
    this.token = localStorage.getItem('scvbt_token');
  }

  public setToken(token: string | null) {
    this.token = token;
    if (token) {
      localStorage.setItem('scvbt_token', token);
    } else {
      localStorage.removeItem('scvbt_token');
    }
  }

  public getToken(): string | null {
    return this.token;
  }

  private async requestMultipart<T>(path: string, formData: FormData): Promise<ApiResponse<T>> {
    const headers: Record<string, string> = { 'Accept': 'application/json' };
    if (this.token) headers['Authorization'] = `Bearer ${this.token}`;
    try {
      const res = await fetch(`${BASE_URL}${path}`, { method: 'POST', headers, body: formData });
      const text = await res.text();
      let json: any = {};
      try { json = text ? JSON.parse(text) : {}; } catch { json = { success: false, error: { code: 'INVALID_RESPONSE', message: `Server error (HTTP ${res.status}).` } }; }
      if (!res.ok || json.success === false) {
        const errorMsg = json.message || json.error?.message || `Request failed with status ${res.status}`;
        return { success: false, message: errorMsg, error: { code: `HTTP_${res.status}`, message: errorMsg } };
      }
      return json as ApiResponse<T>;
    } catch (err: any) {
      return { success: false, error: { code: 'NETWORK_ERROR', message: err.message || 'Network error.' } };
    }
  }

  private async request<T>(path: string, options: RequestInit = {}): Promise<ApiResponse<T>> {
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
      ...(options.headers as Record<string, string> || {}),
    };

    if (this.token) {
      headers['Authorization'] = `Bearer ${this.token}`;
    }

    try {
      const res = await fetch(`${BASE_URL}${path}`, {
        ...options,
        headers,
      });

      const text = await res.text();
      let json: any = null;
      try {
        json = text ? JSON.parse(text) : {};
      } catch {
        json = {
          success: false,
          error: {
            code: 'INVALID_RESPONSE',
            message: `Server error (HTTP ${res.status}). Please check backend service status.`,
          },
        };
      }

      if (!res.ok || json.success === false) {
        const errorMsg = json.message || json.error?.message || `Request failed with status ${res.status}`;
        const fields = json.errors || json.error?.fields;
        return {
          success: false,
          message: errorMsg,
          error: {
            code: `HTTP_${res.status}`,
            message: errorMsg,
            fields,
          },
        };
      }

      return json as ApiResponse<T>;
    } catch (err: any) {
      return {
        success: false,
        error: {
          code: 'NETWORK_ERROR',
          message: err.message || 'Failed to communicate with SCVBT backend service.',
        },
      };
    }
  }

  // --- Profile ---
  public async getProfile() {
    return this.request<any>('/profile');
  }

  // --- Health ---
  public async getHealth() {
    return this.request<{ status: string; timestamp: string }>('/health');
  }

  // --- Verification ---
  public async verifyHash(hash: string) {
    return this.request<VerificationResult>(`/verify/hash/${encodeURIComponent(hash)}`);
  }

  public async verifyRoll(rollNumber: string, institutionName?: string) {
    const query = new URLSearchParams({ rollNumber });
    if (institutionName) query.append('institutionName', institutionName);
    return this.request<{ items: VerificationResult[], total: number }>(`/verify/roll-number?${query.toString()}`);
  }

  public async verifyUuid(uuid: string) {
    return this.request<VerificationResult>(`/verify/certificate/${encodeURIComponent(uuid)}`);
  }

  // --- Blockchain Explorer ---
  public async getNetwork() {
    return this.request<NetworkStatus>('/blockchain/network');
  }

  public async getGas() {
    return this.request<GasEstimate>('/blockchain/gas-estimate');
  }

  public async getBlocks() {
    return this.request<BlockInfo[]>('/blockchain/blocks');
  }

  public async getContract() {
    return this.request<{ contractAddress: string; chainId: number; abi: any[] }>('/blockchain/contract');
  }

  // --- Auth ---
  public async login(data: any) {
    const res = await this.request<UserSession>('/auth/login', {
      method: 'POST',
      body: JSON.stringify(data),
    });
    if (res.success && res.data?.accessToken) {
      this.setToken(res.data.accessToken);
    }
    return res;
  }

  public async register(data: any) {
    return this.request<any>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(data),
    });
  }

  public async verifyOtp(email: string, otp: string) {
    return this.request<any>('/auth/verify-email', {
      method: 'POST',
      body: JSON.stringify({ email, otp }),
    });
  }

  public async changePassword(data: { currentPassword: string; newPassword: string; confirmPassword: string }) {
    return this.request<any>('/profile/password', {
      method: 'POST',
      body: JSON.stringify(data),
    });
  }

  public async logout() {
    await this.request('/auth/logout', { method: 'POST' });
    this.setToken(null);
  }

  // --- Dashboards & Certificate Management ---
  public async getStudentDashboard() {
    return this.request<any>('/student/dashboard');
  }

  public async getUniversityDashboard() {
    return this.request<any>('/university/dashboard');
  }

  public async issueCertificate(data: {
    studentName: string;
    rollNumber: string;
    degree: string;
    programme?: string;
    certificateType: string;
    grade: string;
    passingYear: number;
  }) {
    return this.request<CertificateItem>('/university/certificates', {
      method: 'POST',
      body: JSON.stringify(data),
    });
  }

  public async recordCertificate(certificateId: number) {
    return this.request<any>(`/university/certificates/${certificateId}/record`, {
      method: 'POST',
    });
  }

  public async uploadBulkValidate(file: File) {
    const fd = new FormData();
    fd.append('file', file);
    return this.requestMultipart<any>('/university/certificates/bulk/validate', fd);
  }

  public async createBulkBatch(rows: any[], sourceFileName: string) {
    return this.request<any>('/university/certificates/bulk', {
      method: 'POST',
      body: JSON.stringify({ rows, sourceFileName }),
    });
  }

  public async revokeCertificate(uuid: string, reason: string) {
    return this.request<any>(`/university/certificates/${uuid}/revoke`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    });
  }

  public async getCertificateDetails(uuid: string) {
    return this.request<CertificateItem>(`/certificates/${uuid}`);
  }

  public async getCertificateTimeline(uuid: string) {
    return this.request<any[]>(`/certificates/${uuid}/timeline`);
  }
}

export const api = new ApiClient();
