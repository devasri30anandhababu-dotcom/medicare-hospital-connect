/**
 * Shared Dashboard Shell: Sidebar navigation, Topbar, IST live clock,
 * Notifications panel, Profile dropdown, and Secure Logout.
 */
const MediCareShell = {
  init({ user, title, navItems, onNavigate, onProfileClick }) {
    const sidebar = document.getElementById('sidebar');
    const overlay = document.getElementById('sidebar-overlay');
    const navContainer = document.getElementById('sidebar-nav');

    // Render sidebar nav
    if (navContainer) {
      navContainer.innerHTML = navItems.map(item => {
        if (item.section) {
          return `<div class="nav-section-label">${MediCareAPI.escapeHtml(item.section)}</div>`;
        }
        return `
          <button class="nav-item ${item.active ? 'active' : ''}" data-section="${MediCareAPI.escapeHtml(item.id)}">
            ${item.icon || ''}
            <span>${MediCareAPI.escapeHtml(item.label)}</span>
          </button>
        `;
      }).join('');

      navContainer.querySelectorAll('.nav-item').forEach(btn => {
        btn.addEventListener('click', () => {
          navContainer.querySelectorAll('.nav-item').forEach(b => b.classList.remove('active'));
          btn.classList.add('active');
          sidebar?.classList.remove('open');
          overlay?.classList.remove('open');
          onNavigate(btn.dataset.section);
        });
      });
    }

    // Mobile drawer toggle
    const menuBtn = document.getElementById('mobile-menu-btn');
    if (menuBtn) {
      menuBtn.onclick = () => {
        sidebar?.classList.toggle('open');
        overlay?.classList.toggle('open');
      };
    }
    if (overlay) {
      overlay.onclick = () => {
        sidebar?.classList.remove('open');
        overlay?.classList.remove('open');
      };
    }

    // Topbar title & user info
    const titleEl = document.getElementById('topbar-title');
    if (titleEl) titleEl.textContent = title;

    const nameEl = document.getElementById('topbar-user-name');
    const roleEl = document.getElementById('topbar-user-role');
    const avatarEl = document.getElementById('topbar-avatar');
    if (nameEl) nameEl.textContent = user.fullName;
    if (roleEl) roleEl.textContent = user.role;
    if (avatarEl) avatarEl.textContent = MediCareAPI.initials(user.fullName);

    // IST Clock
    this.startClock();

    // Dropdown toggles
    const notifBtn = document.getElementById('notif-btn');
    const notifPanel = document.getElementById('notif-panel');
    const profileBtn = document.getElementById('profile-btn');
    const profilePanel = document.getElementById('profile-panel');

    if (notifBtn && notifPanel) {
      notifBtn.onclick = async (e) => {
        e.stopPropagation();
        profilePanel?.classList.add('hidden');
        notifPanel.classList.toggle('hidden');
        if (!notifPanel.classList.contains('hidden')) {
          await this.loadNotifications();
        }
      };
    }

    if (profileBtn && profilePanel) {
      profileBtn.onclick = (e) => {
        e.stopPropagation();
        notifPanel?.classList.add('hidden');
        profilePanel.classList.toggle('hidden');
      };
    }

    document.addEventListener('click', () => {
      notifPanel?.classList.add('hidden');
      profilePanel?.classList.add('hidden');
    });
    notifPanel?.addEventListener('click', (e) => e.stopPropagation());
    profilePanel?.addEventListener('click', (e) => e.stopPropagation());

    const markAllBtn = document.getElementById('mark-all-read-btn');
    if (markAllBtn) {
      markAllBtn.onclick = async () => {
        try {
          await MediCareAPI.put('/api/notifications/read-all');
          await this.loadNotifications();
          MediCareAPI.toast('All notifications marked as read.', 'success');
        } catch (err) {
          MediCareAPI.toast(err.message, 'error');
        }
      };
    }

    const profileMenuBtn = document.getElementById('menu-profile-btn');
    if (profileMenuBtn) {
      profileMenuBtn.onclick = () => {
        profilePanel?.classList.add('hidden');
        if (onProfileClick) onProfileClick();
      };
    }

    const logoutBtn = document.getElementById('menu-logout-btn');
    if (logoutBtn) {
      logoutBtn.onclick = () => this.logout();
    }

    this.loadNotifications();
  },

  startClock() {
    const el = document.getElementById('ist-clock');
    if (!el) return;
    const tick = () => {
      el.textContent = new Intl.DateTimeFormat('en-IN', {
        timeZone: 'Asia/Kolkata',
        day: '2-digit',
        month: 'short',
        hour: '2-digit',
        minute: '2-digit',
        hour12: true
      }).format(new Date()) + ' IST';
    };
    tick();
    setInterval(tick, 30000);
  },

  async loadNotifications() {
    const badge = document.getElementById('notif-badge');
    const list = document.getElementById('notif-list');
    try {
      const data = await MediCareAPI.get('/api/notifications');
      if (badge) {
        if (data.unreadCount > 0) {
          badge.textContent = data.unreadCount > 9 ? '9+' : data.unreadCount;
          badge.classList.remove('hidden');
        } else {
          badge.classList.add('hidden');
        }
      }
      if (list) {
        if (!data.items || data.items.length === 0) {
          list.innerHTML = `<div class="empty-state" style="padding:24px"><p>No notifications yet.</p></div>`;
          return;
        }
        list.innerHTML = data.items.map(n => `
          <div class="notif-item ${n.read ? '' : 'unread'}" data-id="${n.id}">
            <div class="notif-title">${MediCareAPI.escapeHtml(n.title)}</div>
            <div class="notif-msg">${MediCareAPI.escapeHtml(n.message)}</div>
            <div class="notif-time">${MediCareAPI.formatIST(n.createdAt)}</div>
          </div>
        `).join('');
        list.querySelectorAll('.notif-item').forEach(el => {
          el.onclick = async () => {
            await MediCareAPI.put(`/api/notifications/${el.dataset.id}/read`);
            this.loadNotifications();
          };
        });
      }
    } catch {
      // ignore background poll failures
    }
  },

  async logout() {
    try {
      await MediCareAPI.post('/api/auth/logout');
    } catch {
      // proceed to login page
    }
    window.location.href = 'login.html';
  }
};
