/**
 * MediCare – Hospital Connect | API & UI Utilities
 * Uses secure session cookies + Spring Security CSRF cookie (XSRF-TOKEN).
 * NO localStorage authentication.
 */
const API_BASE = (() => {
  // If served directly by Spring Boot (port 8080), use relative paths.
  // If opened from a separate static server (e.g., Live Server 5500), target localhost:8080.
  if (window.location.port === '8080') return '';
  if (window.location.protocol === 'file:') return 'http://localhost:8080';
  return 'http://localhost:8080';
})();

const MediCareAPI = {
  csrfReady: false,

  getCookie(name) {
    const match = document.cookie.match(new RegExp('(^|;\\s*)' + name + '=([^;]*)'));
    return match ? decodeURIComponent(match[2]) : null;
  },

  async ensureCsrf() {
    if (!this.getCookie('XSRF-TOKEN')) {
      try {
        await fetch(`${API_BASE}/api/auth/csrf`, { credentials: 'include' });
      } catch (e) {
        console.warn('CSRF initialization failed:', e);
      }
    }
    this.csrfReady = true;
  },

  async request(path, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const isMutating = ['POST', 'PUT', 'PATCH', 'DELETE'].includes(method);
    if (isMutating) {
      await this.ensureCsrf();
    }

    const headers = {
      Accept: 'application/json',
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(options.headers || {})
    };

    if (isMutating) {
      const token = this.getCookie('XSRF-TOKEN');
      if (token) headers['X-XSRF-TOKEN'] = token;
    }

    const res = await fetch(`${API_BASE}${path}`, {
      method,
      headers,
      credentials: 'include',
      body: options.body ? JSON.stringify(options.body) : undefined
    });

    if (res.status === 204) return null;

    let data = null;
    const contentType = res.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
      data = await res.json();
    }

    if (!res.ok) {
      const err = new Error((data && data.message) || `Request failed (${res.status})`);
      err.status = res.status;
      err.fieldErrors = data && data.fieldErrors;
      throw err;
    }
    return data;
  },

  get(path) { return this.request(path, { method: 'GET' }); },
  post(path, body) { return this.request(path, { method: 'POST', body }); },
  put(path, body) { return this.request(path, { method: 'PUT', body }); },
  del(path) { return this.request(path, { method: 'DELETE' }); },

  escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  },

  initials(name) {
    if (!name) return 'MC';
    const cleaned = name.replace(/^Dr\.\s*/i, '').trim();
    const parts = cleaned.split(/\s+/);
    return ((parts[0]?.[0] || '') + (parts[1]?.[0] || parts[0]?.[1] || '')).toUpperCase();
  },

  formatIST(isoString) {
    if (!isoString) return '—';
    try {
      return new Intl.DateTimeFormat('en-IN', {
        timeZone: 'Asia/Kolkata',
        day: '2-digit',
        month: 'short',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
        hour12: true
      }).format(new Date(isoString)) + ' IST';
    } catch {
      return isoString;
    }
  },

  formatDate(dateStr) {
    if (!dateStr) return '—';
    try {
      const [y, m, d] = dateStr.split('-');
      const months = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
      return `${d} ${months[Number(m) - 1]} ${y}`;
    } catch {
      return dateStr;
    }
  },

  statusLabel(status) {
    const map = {
      AVAILABLE: 'Available',
      ON_LEAVE: 'On Leave',
      NOT_AVAILABLE: 'Not Available',
      NOT_ON_DUTY: 'Not On Duty',
      PENDING: 'Pending',
      APPROVED: 'Approved',
      REJECTED: 'Rejected'
    };
    return map[status] || status;
  },

  badgeHtml(status) {
    const s = this.escapeHtml(status || 'NOT_ON_DUTY');
    return `<span class="badge badge-${s}"><span class="badge-dot"></span>${this.escapeHtml(this.statusLabel(status))}</span>`;
  },

  toast(message, type = 'info') {
    let container = document.getElementById('toast-container');
    if (!container) {
      container = document.createElement('div');
      container.id = 'toast-container';
      container.className = 'toast-container';
      document.body.appendChild(container);
    }
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => {
      el.style.opacity = '0';
      el.style.transform = 'translateX(20px)';
      el.style.transition = 'all 0.2s ease';
      setTimeout(() => el.remove(), 220);
    }, 3600);
  },

  openModal({ title, bodyHtml, footerHtml = '', large = false, onMount = null }) {
    this.closeModal();
    const backdrop = document.createElement('div');
    backdrop.id = 'mc-modal-backdrop';
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal ${large ? 'modal-lg' : ''}" role="dialog" aria-modal="true">
        <div class="modal-header">
          <div class="modal-title">${this.escapeHtml(title)}</div>
          <button type="button" class="icon-btn" id="mc-modal-close" aria-label="Close">✕</button>
        </div>
        <div class="modal-body">${bodyHtml}</div>
        ${footerHtml ? `<div class="modal-footer">${footerHtml}</div>` : ''}
      </div>
    `;
    backdrop.addEventListener('click', (e) => {
      if (e.target === backdrop) this.closeModal();
    });
    document.body.appendChild(backdrop);
    document.getElementById('mc-modal-close').onclick = () => this.closeModal();
    if (typeof onMount === 'function') onMount(backdrop);
    return backdrop;
  },

  closeModal() {
    const existing = document.getElementById('mc-modal-backdrop');
    if (existing) existing.remove();
  },

  confirmDialog(title, message, confirmLabel = 'Confirm', danger = false) {
    return new Promise((resolve) => {
      this.openModal({
        title,
        bodyHtml: `<p style="color:var(--text-secondary)">${this.escapeHtml(message)}</p>`,
        footerHtml: `
          <button class="btn btn-outline" id="mc-confirm-cancel">Cancel</button>
          <button class="btn ${danger ? 'btn-danger' : 'btn-primary'}" id="mc-confirm-ok">${this.escapeHtml(confirmLabel)}</button>
        `,
        onMount: () => {
          document.getElementById('mc-confirm-cancel').onclick = () => { this.closeModal(); resolve(false); };
          document.getElementById('mc-confirm-ok').onclick = () => { this.closeModal(); resolve(true); };
        }
      });
    });
  },

  brandMarkSvg() {
    return `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14M5 12h14"/></svg>`;
  },

  async requireRole(expectedRole) {
    try {
      const user = await this.get('/api/auth/me');
      if (user.role !== expectedRole) {
        window.location.href = user.redirectUrl || 'login.html';
        return null;
      }
      return user;
    } catch {
      window.location.href = 'login.html';
      return null;
    }
  }
};

// Global accessibility shortcuts: Escape closes modals, Ctrl/Cmd+K focuses search
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') {
    MediCareAPI.closeModal();
  }
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    const searchEl = document.querySelector('#search-input, #pt-search');
    if (searchEl) {
      e.preventDefault();
      searchEl.focus();
    }
  }
});
