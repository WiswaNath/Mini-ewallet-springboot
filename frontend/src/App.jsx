import React, { useState, useEffect, useCallback } from 'react';
import {
  Wallet,
  ArrowUpRight,
  ArrowDownLeft,
  PlusCircle,
  Send,
  Copy,
  Check,
  LogOut,
  History,
  ShieldCheck
} from 'lucide-react';

const API_BASE_URL = '/api';

const formatRupiah = (amount) =>
  new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    minimumFractionDigits: 0,
  }).format(amount || 0);

const formatDate = (isoString) => {
  if (!isoString) return '-';
  return new Date(isoString).toLocaleString('id-ID', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
};

export default function App() {
  const [token, setToken] = useState(() => localStorage.getItem('ewallet_token') || '');
  const [authMode, setAuthMode] = useState('login'); // 'login' | 'register'
  const [authForm, setAuthForm] = useState({ fullName: '', email: '', password: '' });

  const [wallet, setWallet] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [activeTab, setActiveTab] = useState('transfer'); // 'transfer' | 'topup'
  const [copied, setCopied] = useState(false);

  const [topupAmount, setTopupAmount] = useState('');
  const [transferForm, setTransferForm] = useState({
    targetWalletNumber: '',
    amount: '',
    notes: '',
  });

  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', text: '' });

  const showFeedback = (type, text) => {
    setFeedback({ type, text });
    setTimeout(() => setFeedback({ type: '', text: '' }), 4000);
  };

  const handleLogout = useCallback(() => {
    localStorage.removeItem('ewallet_token');
    setToken('');
    setWallet(null);
    setTransactions([]);
  }, []);

  const apiFetch = useCallback(
    async (endpoint, options = {}) => {
      const headers = {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...options.headers,
      };

      const response = await fetch(`${API_BASE_URL}${endpoint}`, {
        ...options,
        headers,
      });

      if (response.status === 401 || response.status === 403) {
        if (token) handleLogout();
        throw new Error('Sesi berakhir atau akses ditolak. Silakan login ulang.');
      }

      const data = await response.json().catch(() => ({}));
      if (!response.ok) {
        throw new Error(data.message || data.error || 'Terjadi kesalahan pada server.');
      }
      return data;
    },
    [token, handleLogout]
  );

  const loadDashboardData = useCallback(async () => {
    if (!token) return;
    try {
      const [walletData, txData] = await Promise.all([
        apiFetch('/wallets/me'),
        apiFetch('/wallets/transactions'),
      ]);
      setWallet(walletData);
      setTransactions(Array.isArray(txData) ? txData : []);
    } catch (err) {
      showFeedback('error', err.message);
    }
  }, [token, apiFetch]);

  useEffect(() => {
    loadDashboardData();
  }, [loadDashboardData]);

  const handleAuthSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setFeedback({ type: '', text: '' });

    try {
      const endpoint = authMode === 'login' ? '/auth/login' : '/auth/register';
      const payload =
        authMode === 'login'
          ? { email: authForm.email, password: authForm.password }
          : authForm;

      const data = await apiFetch(endpoint, {
        method: 'POST',
        body: JSON.stringify(payload),
      });

      if (data.token) {
        localStorage.setItem('ewallet_token', data.token);
        setToken(data.token);
        setAuthForm({ fullName: '', email: '', password: '' });
      } else {
        setAuthMode('login');
        showFeedback('success', 'Registrasi berhasil! Silakan login.');
      }
    } catch (err) {
      showFeedback('error', err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleTopup = async (e) => {
    e.preventDefault();
    const numericAmount = Number(topupAmount);
    if (!numericAmount || numericAmount <= 0) {
      return showFeedback('error', 'Masukkan nominal top-up yang valid.');
    }

    setLoading(true);
    try {
      await apiFetch('/wallets/topup', {
        method: 'POST',
        body: JSON.stringify({
          amount: numericAmount,
          idempotencyKey: `topup-${crypto.randomUUID()}`,
        }),
      });
      setTopupAmount('');
      showFeedback('success', `Top-up ${formatRupiah(numericAmount)} berhasil!`);
      await loadDashboardData();
    } catch (err) {
      showFeedback('error', err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleTransfer = async (e) => {
    e.preventDefault();
    const numericAmount = Number(transferForm.amount);
    if (!transferForm.targetWalletNumber.trim() || !numericAmount || numericAmount <= 0) {
      return showFeedback('error', 'Lengkapi nomor dompet tujuan dan nominal transfer.');
    }

    setLoading(true);
    try {
      await apiFetch('/wallets/transfer', {
        method: 'POST',
        body: JSON.stringify({
          targetWalletNumber: transferForm.targetWalletNumber.trim(),
          amount: numericAmount,
          idempotencyKey: `tf-${crypto.randomUUID()}`,
          notes: transferForm.notes.trim() || 'Transfer Saldo',
        }),
      });
      setTransferForm({ targetWalletNumber: '', amount: '', notes: '' });
      showFeedback('success', `Transfer ${formatRupiah(numericAmount)} berhasil!`);
      await loadDashboardData();
    } catch (err) {
      showFeedback('error', err.message);
    } finally {
      setLoading(false);
    }
  };

  const copyWalletNumber = () => {
    if (!wallet?.walletNumber) return;
    navigator.clipboard.writeText(wallet.walletNumber);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  // ================= HALAMAN LOGIN / REGISTER =================
  if (!token) {
    return (
      <div className="min-h-screen bg-zinc-950 text-zinc-100 flex items-center justify-center p-4">
        <div className="w-full max-w-md bg-zinc-900 border border-zinc-800 rounded-2xl p-7 space-y-6 shadow-xl">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-xl bg-cyan-500/10 border border-cyan-500/30 flex items-center justify-center text-cyan-400">
              <Wallet className="w-6 h-6" />
            </div>
            <div>
              <h1 className="text-xl font-bold tracking-tight">Mini E-Wallet</h1>
              <p className="text-xs text-zinc-400 font-mono">Spring Boot + JWT Client</p>
            </div>
          </div>

          <div className="grid grid-cols-2 bg-zinc-950 p-1 rounded-lg border border-zinc-800">
            <button
              type="button"
              onClick={() => setAuthMode('login')}
              className={`py-2 text-xs font-semibold rounded-md transition ${
                authMode === 'login' ? 'bg-zinc-800 text-white' : 'text-zinc-400 hover:text-zinc-200'
              }`}
            >
              Login
            </button>
            <button
              type="button"
              onClick={() => setAuthMode('register')}
              className={`py-2 text-xs font-semibold rounded-md transition ${
                authMode === 'register' ? 'bg-zinc-800 text-white' : 'text-zinc-400 hover:text-zinc-200'
              }`}
            >
              Register
            </button>
          </div>

          {feedback.text && (
            <div
              className={`text-xs px-3.5 py-2.5 rounded-lg border ${
                feedback.type === 'error'
                  ? 'bg-red-500/10 border-red-500/30 text-red-300'
                  : 'bg-emerald-500/10 border-emerald-500/30 text-emerald-300'
              }`}
            >
              {feedback.text}
            </div>
          )}

          <form onSubmit={handleAuthSubmit} className="space-y-4">
            {authMode === 'register' && (
              <div>
                <label className="block text-xs text-zinc-400 mb-1.5">Nama Lengkap</label>
                <input
                  type="text"
                  required
                  placeholder="Wiswa Nath"
                  value={authForm.fullName}
                  onChange={(e) => setAuthForm({ ...authForm, fullName: e.target.value })}
                  className="w-full bg-zinc-950 border border-zinc-800 rounded-lg px-3.5 py-2.5 text-sm focus:outline-none focus:border-cyan-500"
                />
              </div>
            )}

            <div>
              <label className="block text-xs text-zinc-400 mb-1.5">Email</label>
              <input
                type="email"
                required
                placeholder="wiswa@test.com"
                value={authForm.email}
                onChange={(e) => setAuthForm({ ...authForm, email: e.target.value })}
                className="w-full bg-zinc-950 border border-zinc-800 rounded-lg px-3.5 py-2.5 text-sm focus:outline-none focus:border-cyan-500"
              />
            </div>

            <div>
              <label className="block text-xs text-zinc-400 mb-1.5">Password</label>
              <input
                type="password"
                required
                placeholder="••••••••"
                value={authForm.password}
                onChange={(e) => setAuthForm({ ...authForm, password: e.target.value })}
                className="w-full bg-zinc-950 border border-zinc-800 rounded-lg px-3.5 py-2.5 text-sm focus:outline-none focus:border-cyan-500"
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full bg-cyan-500 hover:bg-cyan-400 disabled:opacity-50 text-zinc-950 font-semibold py-2.5 rounded-lg text-sm transition cursor-pointer"
            >
              {loading ? 'Memproses...' : authMode === 'login' ? 'Masuk ke Wallet' : 'Buat Akun Baru'}
            </button>
          </form>
        </div>
      </div>
    );
  }

  // ================= HALAMAN DASHBOARD WALLET =================
  return (
    <div className="min-h-screen bg-zinc-950 text-zinc-100 pb-16">
      {/* Top Navbar */}
      <header className="border-b border-zinc-800/80 bg-zinc-950/90 backdrop-blur sticky top-0 z-20">
        <div className="max-w-4xl mx-auto px-4 py-4 flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <Wallet className="w-5 h-5 text-cyan-400" />
            <span className="font-bold tracking-tight text-sm md:text-base">Mini E-Wallet</span>
          </div>
          <div className="flex items-center gap-4">
            <span className="text-xs text-zinc-400 hidden sm:inline">
              Halo, <strong className="text-zinc-200">{wallet?.ownerName || 'User'}</strong>
            </span>
            <button
              onClick={handleLogout}
              className="flex items-center gap-1.5 text-xs bg-zinc-900 hover:bg-zinc-800 border border-zinc-800 px-3 py-1.5 rounded-lg text-zinc-300 transition cursor-pointer"
            >
              <LogOut className="w-3.5 h-3.5 text-red-400" />
              Logout
            </button>
          </div>
        </div>
      </header>

      <main className="max-w-4xl mx-auto px-4 pt-8 space-y-6">
        {feedback.text && (
          <div
            className={`text-xs px-4 py-3 rounded-xl border ${
              feedback.type === 'error'
                ? 'bg-red-500/10 border-red-500/30 text-red-300'
                : 'bg-emerald-500/10 border-emerald-500/30 text-emerald-300'
            }`}
          >
            {feedback.text}
          </div>
        )}

        {/* Kartu Saldo */}
        <div className="bg-gradient-to-br from-zinc-900 via-zinc-900 to-cyan-950/40 border border-zinc-800 rounded-2xl p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-6">
          <div className="space-y-1.5">
            <span className="text-xs font-mono uppercase tracking-wider text-zinc-400">
              Total Saldo Aktif
            </span>
            <h2 className="text-3xl md:text-4xl font-bold tracking-tight text-white">
              {formatRupiah(wallet?.balance)}
            </h2>
            <div className="flex items-center gap-2 pt-2">
              <span className="text-xs font-mono bg-zinc-950/90 border border-zinc-800 px-3 py-1 rounded-md text-cyan-400">
                No. Wallet: {wallet?.walletNumber || 'Memuat...'}
              </span>
              <button
                onClick={copyWalletNumber}
                title="Salin Nomor Wallet"
                className="p-1.5 bg-zinc-950 hover:bg-zinc-800 border border-zinc-800 rounded-md text-zinc-400 hover:text-white transition cursor-pointer"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
              </button>
            </div>
          </div>

          <div className="flex items-center gap-2 text-xs text-zinc-400 bg-zinc-950/70 border border-zinc-800/80 px-3.5 py-2.5 rounded-xl self-start sm:self-center">
            <ShieldCheck className="w-4 h-4 text-cyan-400 shrink-0" />
            <span>Idempotency &amp; Pessimistic Lock Active</span>
          </div>
        </div>

        {/* Grid Transaksi & Mutasi */}
        <div className="grid grid-cols-1 lg:grid-cols-5 gap-6">
          {/* Kolom Kiri: Form Transfer / Top-Up */}
          <div className="lg:col-span-2 bg-zinc-900/70 border border-zinc-800 rounded-2xl p-5 space-y-5 self-start">
            <div className="grid grid-cols-2 bg-zinc-950 p-1 rounded-lg border border-zinc-800">
              <button
                type="button"
                onClick={() => setActiveTab('transfer')}
                className={`flex items-center justify-center gap-1.5 py-2 text-xs font-semibold rounded-md transition cursor-pointer ${
                  activeTab === 'transfer' ? 'bg-zinc-800 text-cyan-400' : 'text-zinc-400 hover:text-zinc-200'
                }`}
              >
                <Send className="w-3.5 h-3.5" />
                Transfer
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('topup')}
                className={`flex items-center justify-center gap-1.5 py-2 text-xs font-semibold rounded-md transition cursor-pointer ${
                  activeTab === 'topup' ? 'bg-zinc-800 text-cyan-400' : 'text-zinc-400 hover:text-zinc-200'
                }`}
              >
                <PlusCircle className="w-3.5 h-3.5" />
                Top Up
              </button>
            </div>

            {activeTab === 'transfer' ? (
              <form onSubmit={handleTransfer} className="space-y-3.5">
                <div>
                  <label className="block text-xs text-zinc-400 mb-1">Nomor Wallet Tujuan</label>
                  <input
                    type="text"
                    required
                    placeholder="Contoh: 883075259223"
                    value={transferForm.targetWalletNumber}
                    onChange={(e) =>
                      setTransferForm({ ...transferForm, targetWalletNumber: e.target.value })
                    }
                    className="w-full bg-zinc-950 border border-zinc-800 rounded-lg px-3 py-2 text-sm font-mono focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div>
                  <label className="block text-xs text-zinc-400 mb-1">Nominal (Rp)</label>
                  <input
                    type="number"
                    min="1000"
                    required
                    placeholder="50000"
                    value={transferForm.amount}
                    onChange={(e) => setTransferForm({ ...transferForm, amount: e.target.value })}
                    className="w-full bg-zinc-950 border border-zinc-800 rounded-lg px-3 py-2 text-sm focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div>
                  <label className="block text-xs text-zinc-400 mb-1">Catatan (Opsional)</label>
                  <input
                    type="text"
                    placeholder="Bayar makan siang"
                    value={transferForm.notes}
                    onChange={(e) => setTransferForm({ ...transferForm, notes: e.target.value })}
                    className="w-full bg-zinc-950 border border-zinc-800 rounded-lg px-3 py-2 text-sm focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <button
                  type="submit"
                  disabled={loading}
                  className="w-full bg-cyan-500 hover:bg-cyan-400 disabled:opacity-50 text-zinc-950 font-semibold py-2.5 rounded-lg text-sm transition cursor-pointer"
                >
                  {loading ? 'Mengirim...' : 'Kirim Saldo Sekarang'}
                </button>
              </form>
            ) : (
              <form onSubmit={handleTopup} className="space-y-4">
                <div>
                  <label className="block text-xs text-zinc-400 mb-1">Nominal Top-Up (Rp)</label>
                  <input
                    type="number"
                    min="1000"
                    required
                    placeholder="100000"
                    value={topupAmount}
                    onChange={(e) => setTopupAmount(e.target.value)}
                    className="w-full bg-zinc-950 border border-zinc-800 rounded-lg px-3 py-2 text-sm focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div className="grid grid-cols-2 gap-2">
                  {[50000, 100000, 250000, 500000].map((preset) => (
                    <button
                      key={preset}
                      type="button"
                      onClick={() => setTopupAmount(String(preset))}
                      className="text-xs font-mono bg-zinc-950 hover:bg-zinc-800 border border-zinc-800 py-1.5 rounded-md text-zinc-300 transition cursor-pointer"
                    >
                      +{formatRupiah(preset)}
                    </button>
                  ))}
                </div>

                <button
                  type="submit"
                  disabled={loading}
                  className="w-full bg-cyan-500 hover:bg-cyan-400 disabled:opacity-50 text-zinc-950 font-semibold py-2.5 rounded-lg text-sm transition cursor-pointer"
                >
                  {loading ? 'Memproses...' : 'Konfirmasi Top-Up'}
                </button>
              </form>
            )}
          </div>

          {/* Kolom Kanan: Riwayat Transaksi */}
          <div className="lg:col-span-3 bg-zinc-900/70 border border-zinc-800 rounded-2xl p-5 space-y-4">
            <div className="flex items-center justify-between border-b border-zinc-800 pb-3">
              <div className="flex items-center gap-2">
                <History className="w-4 h-4 text-cyan-400" />
                <h3 className="text-sm font-semibold">Riwayat Mutasi</h3>
              </div>
              <span className="text-xs font-mono text-zinc-500">{transactions.length} transaksi</span>
            </div>

            {transactions.length === 0 ? (
              <p className="text-xs text-zinc-500 text-center py-10">
                Belum ada riwayat transaksi. Lakukan Top-Up atau Transfer untuk memulai.
              </p>
            ) : (
              <div className="space-y-2.5 max-h-[420px] overflow-y-auto pr-1">
                {transactions.map((tx) => {
                  const isIncoming = tx.direction === 'IN';
                  return (
                    <div
                      key={tx.id}
                      className="bg-zinc-950/90 border border-zinc-800/90 rounded-xl p-3.5 flex items-center justify-between gap-3"
                    >
                      <div className="flex items-start gap-3">
                        <div
                          className={`w-9 h-9 rounded-lg flex items-center justify-center shrink-0 mt-0.5 ${
                            isIncoming
                              ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                              : 'bg-rose-500/10 text-rose-400 border border-rose-500/20'
                          }`}
                        >
                          {isIncoming ? (
                            <ArrowDownLeft className="w-4 h-4" />
                          ) : (
                            <ArrowUpRight className="w-4 h-4" />
                          )}
                        </div>
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="text-xs font-semibold text-zinc-200">{tx.type}</span>
                            <span className="text-[11px] text-zinc-500 font-mono">
                              {isIncoming
                                ? `dari ${tx.senderWalletNumber}`
                                : `ke ${tx.receiverWalletNumber}`}
                            </span>
                          </div>
                          <p className="text-xs text-zinc-400 mt-0.5">{tx.notes || '-'}</p>
                          <span className="text-[10px] font-mono text-zinc-500">
                            {formatDate(tx.createdAt)}
                          </span>
                        </div>
                      </div>

                      <span
                        className={`text-sm font-mono font-semibold shrink-0 ${
                          isIncoming ? 'text-emerald-400' : 'text-rose-400'
                        }`}
                      >
                        {isIncoming ? '+' : '-'}
                        {formatRupiah(tx.amount)}
                      </span>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      </main>
    </div>
  );
}