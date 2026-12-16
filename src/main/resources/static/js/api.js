/* ===== Token saxlanması ===== */
const Auth = {
    get access()  { return localStorage.getItem('accessToken'); },
    get refresh() { return localStorage.getItem('refreshToken'); },
    get user() {
        try { return JSON.parse(localStorage.getItem('user')); } catch { return null; }
    },
    save(data) {
        localStorage.setItem('accessToken', data.accessToken);
        localStorage.setItem('refreshToken', data.refreshToken);
        if (data.user) localStorage.setItem('user', JSON.stringify(data.user));
    },
    clear() {
        ['accessToken', 'refreshToken', 'user'].forEach(k => localStorage.removeItem(k));
    }
};

/* ===== Köməkçi funksiyalar ===== */
const Fmt = {
    money: n => new Intl.NumberFormat('az-AZ', { style: 'currency', currency: 'AZN' }).format(Number(n) || 0),
    esc: s => String(s ?? '').replace(/[&<>"']/g, c =>
        ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])),
    today() {
        const d = new Date();
        return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
    }
};

class ApiError extends Error {
    constructor(message, status, details) {
        super(message);
        this.status = status;
        this.details = details;
    }
}

function redirectToLogin() {
    Auth.clear();
    location.replace('login.html');
}

/* ===== Refresh: eyni anda yalnız bir dəfə ===== */
// Paralel sorğular eyni anda 401 alsa, hamısı BİR refresh çağırışını gözləyir.
// Əks halda hər biri eyni refresh token-i göndərər və backend bunu
// "token təkrar istifadə olundu" kimi görüb bütün sessiyanı bağlayar.
let refreshPromise = null;

function refreshTokens() {
    if (!refreshPromise) {
        refreshPromise = (async () => {
            const refreshToken = Auth.refresh;
            if (!refreshToken) throw new Error('No refresh token');

            const res = await fetch('/api/auth/refresh', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ refreshToken })
            });
            const json = await res.json().catch(() => null);
            if (!res.ok) throw new Error(json?.message || 'Refresh failed');
            Auth.save(json.data);
        })().finally(() => { refreshPromise = null; });
    }
    return refreshPromise;
}

/* ===== Əsas sorğu funksiyası ===== */
async function request(path, { method = 'GET', body, auth = true, retry = true } = {}) {
    const headers = {};
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    if (auth && Auth.access) headers['Authorization'] = `Bearer ${Auth.access}`;

    const res = await fetch(path, {
        method,
        headers,
        body: body !== undefined ? JSON.stringify(body) : undefined
    });

    if (res.status === 401 && auth && retry) {
        try {
            await refreshTokens();
        } catch {
            redirectToLogin();
            throw new ApiError('Session expired. Please sign in again.', 401);
        }
        return request(path, { method, body, auth, retry: false });
    }

    const json = await res.json().catch(() => null);
    if (!res.ok) {
        throw new ApiError(json?.message || 'Request failed', res.status, json?.data);
    }
    return json?.data ?? null;
}