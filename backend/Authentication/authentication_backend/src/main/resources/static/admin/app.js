/* ==============================================================
   StudyY Admin - giao dien quan tri (vanilla JS, khong build step)
   API: /api/v1/admin
   ============================================================== */

(function () {
  'use strict';

  var API = '/api/v1/admin';
  var TOKEN_KEY = 'studyy.admin.token';
  var USER_KEY = 'studyy.admin.username';

  var state = {
    token: localStorage.getItem(TOKEN_KEY) || '',
    username: localStorage.getItem(USER_KEY) || '',
    view: 'dashboard',
    users: {
      q: '',
      status: 'all',
      page: 0,
      size: 20,
      sort: 'createdAt,desc',
      totalPages: 1,
      totalElements: 0,
      items: []
    },
    audit: { page: 0, size: 20, totalPages: 1, totalElements: 0 },
    detailId: null,
    lastFocused: null
  };

  var VIEW_META = {
    dashboard: {
      title: 'Tổng quan',
      subtitle: 'Số liệu hệ thống xác thực StudyY'
    },
    users: {
      title: 'Người dùng',
      subtitle: 'Tìm kiếm, khóa và hỗ trợ tài khoản'
    },
    audit: {
      title: 'Nhật ký thao tác',
      subtitle: 'Mọi thay đổi do quản trị viên thực hiện'
    }
  };

  // Cac man bo sung (content.js) dang ky o day: { meta: {title, subtitle}, load: fn }
  var extraViews = {};

  // ------------------------------------------------------------------
  // Tien ich chung
  // ------------------------------------------------------------------

  function $(id) {
    return document.getElementById(id);
  }

  function esc(value) {
    if (value === null || value === undefined) {
      return '';
    }
    return String(value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  var dateFormatter = new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });

  var timeFormatter = new Intl.DateTimeFormat('vi-VN', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  });

  function fmtDate(value) {
    if (!value) {
      return '—';
    }
    var date = new Date(value);
    return isNaN(date.getTime()) ? '—' : dateFormatter.format(date);
  }

  function fmtRelative(value) {
    if (!value) {
      return 'Chưa đăng nhập';
    }
    var date = new Date(value);
    if (isNaN(date.getTime())) {
      return '—';
    }
    var diff = Date.now() - date.getTime();
    var minutes = Math.round(diff / 60000);

    if (minutes < 1) return 'Vừa xong';
    if (minutes < 60) return minutes + ' phút trước';

    var hours = Math.round(minutes / 60);
    if (hours < 24) return hours + ' giờ trước';

    var days = Math.round(hours / 24);
    if (days < 30) return days + ' ngày trước';

    return fmtDate(value);
  }

  function fmtNumber(value) {
    return new Intl.NumberFormat('vi-VN').format(value || 0);
  }

  function initials(user) {
    var first = (user.firstName || '').trim().charAt(0);
    var last = (user.lastName || user.fullName || '').trim().charAt(0);
    var text = (last + first).trim();
    return text || '?';
  }

  /**
   * Dinh danh hien thi cua mot tai khoan.
   * Tai khoan Google chua lien ket so dien thoai chi co email.
   */
  function identity(user) {
    if (user.phoneNumber) {
      return user.phoneNumber;
    }
    if (user.email) {
      return user.email;
    }
    return '#' + user.id;
  }

  /** Dong phu duoi ten: so dien thoai, hoac email voi tai khoan Google. */
  function subLine(user) {
    if (user.phoneNumber) {
      return user.phoneNumber;
    }
    if (user.email) {
      return user.email + ' (chưa liên kết SĐT)';
    }
    return 'Chưa liên kết số điện thoại';
  }

  function ApiError(status, message) {
    this.status = status;
    this.message = message;
  }

  async function api(path, options) {
    options = options || {};

    var headers = {};
    var body;
    if (options.raw) {
      // Gui nguyen byte tep (anh, tep nhap): khong boc JSON
      headers['Content-Type'] = 'application/octet-stream';
      body = options.raw;
    } else if (options.body) {
      headers['Content-Type'] = 'application/json';
      body = JSON.stringify(options.body);
    }
    if (state.token) {
      headers['Authorization'] = 'Bearer ' + state.token;
    }

    var response;

    try {
      response = await fetch(API + path, {
        method: options.method || 'GET',
        headers: headers,
        body: body
      });
    } catch (networkError) {
      throw new ApiError(0, 'Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại.');
    }

    // Tai anh (can header Authorization nen khong dung duoc <img src> truc tiep)
    if (options.blob && response.ok) {
      return response.blob();
    }

    var payload = null;
    try {
      payload = await response.json();
    } catch (parseError) {
      payload = null;
    }

    if (!response.ok) {
      if (response.status === 401 && path.indexOf('/auth/login') !== 0) {
        logout(true);
      }
      throw new ApiError(
        response.status,
        (payload && payload.message) || 'Máy chủ trả về lỗi ' + response.status
      );
    }

    // Tra ve kem canh bao (vd. anh khong tai duoc) de man hinh noi dung hien cho nguoi dung
    if (payload && payload.data && payload.data.warnings && payload.data.warnings.length) {
      payload.data.warnings.forEach(function (w) { toast(w, 'error'); });
    }

    return payload ? payload.data : null;
  }

  // ------------------------------------------------------------------
  // Thong bao
  // ------------------------------------------------------------------

  function toast(message, kind) {
    var wrap = $('toasts');
    var node = document.createElement('div');
    node.className = 'toast toast--' + (kind || 'info');

    var iconId = kind === 'error'
      ? 'i-warning'
      : (kind === 'ok' ? 'i-check' : 'i-shield');

    node.innerHTML =
      '<svg class="icon" aria-hidden="true"><use href="#' + iconId + '"></use></svg>' +
      '<span>' + esc(message) + '</span>';

    wrap.appendChild(node);

    // Gioi han 3 thong bao cung luc de khong che mat noi dung.
    while (wrap.children.length > 3) {
      wrap.firstElementChild.remove();
    }

    setTimeout(function () {
      node.remove();
    }, 4600);
  }

  // ------------------------------------------------------------------
  // Dang nhap / dang xuat
  // ------------------------------------------------------------------

  function showLogin(message) {
    $('app-view').hidden = true;
    $('login-view').hidden = false;

    var error = $('login-error');
    if (message) {
      error.textContent = message;
      error.hidden = false;
    } else {
      error.hidden = true;
    }

    $('login-password').value = '';
    $('login-username').focus();
  }

  function showApp() {
    $('login-view').hidden = true;
    $('app-view').hidden = false;
    $('admin-username').textContent = state.username || 'admin';
    setView('dashboard');
  }

  function logout(expired) {
    state.token = '';
    state.username = '';
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    closeDrawer();
    closeModal();
    showLogin(
      expired
        ? 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.'
        : ''
    );
  }

  async function handleLogin(event) {
    event.preventDefault();

    var username = $('login-username').value.trim();
    var password = $('login-password').value;
    var button = $('login-submit');
    var error = $('login-error');

    error.hidden = true;

    if (!username || !password) {
      error.textContent = 'Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.';
      error.hidden = false;
      return;
    }

    button.disabled = true;
    button.textContent = 'Đang đăng nhập…';

    try {
      var data = await api('/auth/login', {
        method: 'POST',
        body: { username: username, password: password }
      });

      state.token = data.accessToken;
      state.username = data.username;

      localStorage.setItem(TOKEN_KEY, data.accessToken);
      localStorage.setItem(USER_KEY, data.username);

      showApp();
      toast('Đăng nhập thành công', 'ok');
    } catch (loginError) {
      error.textContent = loginError.message;
      error.hidden = false;
      $('login-password').select();
    } finally {
      button.disabled = false;
      button.textContent = 'Đăng nhập';
    }
  }

  // ------------------------------------------------------------------
  // Dieu huong
  // ------------------------------------------------------------------

  function setView(view) {
    state.view = view;

    var meta = VIEW_META[view] || extraViews[view].meta;
    $('page-title').textContent = meta.title;
    $('page-subtitle').textContent = meta.subtitle;

    ['dashboard', 'users', 'audit'].concat(Object.keys(extraViews)).forEach(function (name) {
      $('view-' + name).hidden = name !== view;
    });

    document.querySelectorAll('.nav__item').forEach(function (button) {
      if (button.dataset.view === view) {
        button.setAttribute('aria-current', 'page');
      } else {
        button.removeAttribute('aria-current');
      }
    });

    if (view === 'dashboard') {
      loadStats();
    } else if (view === 'users') {
      loadUsers();
    } else if (extraViews[view]) {
      extraViews[view].load();
    } else {
      loadAudit();
    }
  }

  // ------------------------------------------------------------------
  // Tong quan
  // ------------------------------------------------------------------

  async function loadStats() {
    try {
      var stats = await api('/stats');

      document.querySelectorAll('[data-stat]').forEach(function (node) {
        var key = node.dataset.stat;
        node.textContent = fmtNumber(stats[key]);
      });

      renderAttention(stats);
      if (window.StudyYAdmin && window.StudyYAdmin.loadCharts) {
        window.StudyYAdmin.loadCharts();
      }
      markUpdated();
    } catch (error) {
      if (error.status === 401) return;
      toast(error.message, 'error');
    }
  }

  function renderAttention(stats) {
    var list = $('attention-list');
    var items = [];

    if (stats.lockedUsers > 0) {
      items.push(
        '<strong>' + fmtNumber(stats.lockedUsers) + '</strong> tài khoản đang bị khóa'
      );
    }

    if (stats.unverifiedUsers > 0) {
      items.push(
        '<strong>' + fmtNumber(stats.unverifiedUsers) + '</strong> tài khoản chưa xác minh TOTP'
      );
    }

    if (stats.totalUsers - stats.totpEnabledUsers > 0) {
      items.push(
        '<strong>' + fmtNumber(stats.totalUsers - stats.totpEnabledUsers) +
        '</strong> tài khoản chưa bật xác thực hai lớp'
      );
    }

    if (!items.length) {
      list.innerHTML =
        '<li>Không có vấn đề nào cần xử lý. Hệ thống đang ổn định.</li>';
      return;
    }

    list.innerHTML = items.map(function (text) {
      return '<li>' + text + '</li>';
    }).join('');
  }

  function markUpdated() {
    var node = $('last-updated');
    node.textContent = 'Cập nhật lúc ' + timeFormatter.format(new Date());
    node.classList.add('is-live');
  }

  // ------------------------------------------------------------------
  // Danh sach nguoi dung
  // ------------------------------------------------------------------

  async function loadUsers() {
    var tbody = $('users-tbody');

    var params = new URLSearchParams({
      status: state.users.status,
      page: String(state.users.page),
      size: String(state.users.size),
      sort: state.users.sort
    });

    if (state.users.q) {
      params.set('q', state.users.q);
    }

    try {
      var data = await api('/users?' + params.toString());

      state.users.items = data.content;
      state.users.totalPages = Math.max(data.totalPages, 1);
      state.users.totalElements = data.totalElements;

      renderUsers();
      markUpdated();
    } catch (error) {
      if (error.status === 401) return;
      tbody.innerHTML = emptyRow(7, 'Không tải được danh sách',
        error.message);
    }
  }

  function renderUsers() {
    var tbody = $('users-tbody');
    var items = state.users.items;

    if (!items.length) {
      tbody.innerHTML = emptyRow(
        7,
        'Không tìm thấy người dùng',
        state.users.q
          ? 'Thử từ khóa khác hoặc bỏ bộ lọc trạng thái.'
          : 'Chưa có tài khoản nào khớp bộ lọc hiện tại.'
      );
    } else {
      tbody.innerHTML = items.map(userRow).join('');
    }

    var from = items.length ? state.users.page * state.users.size + 1 : 0;
    var to = state.users.page * state.users.size + items.length;

    $('users-count').textContent =
      fmtNumber(state.users.totalElements) + ' người dùng · hiển thị ' +
      fmtNumber(from) + '–' + fmtNumber(to);

    $('page-label').textContent =
      (state.users.page + 1) + ' / ' + state.users.totalPages;

    $('prev-page').disabled = state.users.page === 0;
    $('next-page').disabled =
      state.users.page + 1 >= state.users.totalPages;
  }

  function userRow(user) {
    var status = [];

    if (user.locked) {
      status.push('<span class="badge badge--danger">Bị khóa</span>');
    }

    if (user.googleLinked) {
      status.push('<span class="badge badge--neutral">Google</span>');
    }

    status.push(
      user.phoneNumber
        ? (user.phoneVerified
            ? '<span class="badge badge--ok">Đã xác minh</span>'
            : '<span class="badge badge--warn">Chưa xác minh</span>')
        : '<span class="badge badge--warn">Chưa liên kết SĐT</span>'
    );

    var lockAction = user.locked ? 'unlock' : 'lock';
    var lockLabel = user.locked ? 'Mở khóa tài khoản' : 'Khóa tài khoản';
    var lockIcon = user.locked ? 'i-unlock' : 'i-lock';

    return '' +
      '<tr data-id="' + user.id + '">' +
        '<td>' +
          '<div class="user-cell">' +
            '<span class="avatar" aria-hidden="true">' + esc(initials(user)) + '</span>' +
            '<span class="user-cell__meta">' +
              '<strong>' + esc(user.fullName || '—') + '</strong>' +
              '<span>' + esc(subLine(user)) + '</span>' +
            '</span>' +
          '</div>' +
        '</td>' +
        '<td><div class="badges">' + status.join('') + '</div></td>' +
        '<td class="col-totp">' +
          (user.totpEnabled
            ? '<span class="badge badge--info">Đã bật</span>'
            : '<span class="badge badge--neutral">Chưa bật</span>') +
        '</td>' +
        '<td class="col-sessions num">' + fmtNumber(user.activeSessions) + '</td>' +
        '<td class="col-login date">' +
          esc(fmtRelative(user.lastLoginAt)) +
        '</td>' +
        '<td class="col-created date">' + esc(fmtDate(user.createdAt)) + '</td>' +
        '<td class="col-actions">' +
          '<div class="row-actions">' +
            '<button class="icon-btn" type="button" data-action="detail" ' +
              'data-id="' + user.id + '" title="Xem chi tiết" ' +
              'aria-label="Xem chi tiết ' + esc(identity(user)) + '">' +
              '<svg class="icon" aria-hidden="true"><use href="#i-users"></use></svg>' +
            '</button>' +
            '<button class="icon-btn" type="button" data-action="' + lockAction + '" ' +
              'data-id="' + user.id + '" title="' + lockLabel + '" ' +
              'aria-label="' + lockLabel + ' ' + esc(identity(user)) + '">' +
              '<svg class="icon" aria-hidden="true"><use href="#' + lockIcon + '"></use></svg>' +
            '</button>' +
          '</div>' +
        '</td>' +
      '</tr>';
  }

  function emptyRow(colspan, title, hint) {
    return '<tr><td colspan="' + colspan + '">' +
      '<div class="empty"><strong>' + esc(title) + '</strong>' +
      esc(hint) + '</div></td></tr>';
  }

  // ------------------------------------------------------------------
  // Chi tiet + hanh dong
  // ------------------------------------------------------------------

  async function openUser(userId) {
    state.detailId = userId;
    state.lastFocused = document.activeElement;

    openDrawer();

    $('drawer-title').textContent = 'Đang tải…';
    $('drawer-subtitle').textContent = '';
    $('drawer-body').innerHTML = '<div class="skeleton" style="height:180px"></div>';
    $('drawer-actions').innerHTML = '';

    try {
      var user = await api('/users/' + userId);
      renderDetail(user);
    } catch (error) {
      if (error.status === 401) return;
      $('drawer-title').textContent = 'Không tải được dữ liệu';
      $('drawer-body').innerHTML =
        '<p class="form-error">' + esc(error.message) + '</p>';
    }
  }

  function renderDetail(user) {
    $('drawer-title').textContent = user.fullName || identity(user);
    $('drawer-subtitle').textContent =
      identity(user) + ' · mã #' + user.id;

    var statusBadges = [];

    if (user.locked) {
      statusBadges.push('<span class="badge badge--danger">Bị khóa</span>');
    }
    if (user.googleLinked) {
      statusBadges.push('<span class="badge badge--neutral">Đăng nhập Google</span>');
    }
    statusBadges.push(
      user.phoneNumber
        ? (user.phoneVerified
            ? '<span class="badge badge--ok">Đã xác minh</span>'
            : '<span class="badge badge--warn">Chưa xác minh</span>')
        : '<span class="badge badge--warn">Chưa liên kết SĐT</span>'
    );
    statusBadges.push(
      user.totpEnabled
        ? '<span class="badge badge--info">TOTP đang bật</span>'
        : '<span class="badge badge--neutral">TOTP chưa bật</span>'
    );

    var body =
      '<div class="badges" style="margin-bottom:18px">' +
        statusBadges.join('') +
      '</div>' +
      '<dl class="detail-list">' +
        '<dt>Số điện thoại</dt><dd class="mono">' +
          (user.phoneNumber
            ? esc(user.phoneNumber)
            : '<span class="badge badge--warn">Chưa liên kết</span>') +
        '</dd>' +
        '<dt>Email</dt><dd class="mono">' +
          (user.email ? esc(user.email) : '—') +
        '</dd>' +
        '<dt>Họ và tên</dt><dd>' + esc(user.fullName || '—') + '</dd>' +
        '<dt>Ngày đăng ký</dt><dd class="mono">' + esc(fmtDate(user.createdAt)) + '</dd>' +
        '<dt>Đăng nhập gần nhất</dt><dd class="mono">' + esc(fmtDate(user.lastLoginAt)) + '</dd>' +
        '<dt>Phiên hoạt động</dt><dd class="mono">' + fmtNumber(user.activeSessions) + '</dd>' +
        '<dt>Mã khôi phục còn lại</dt><dd class="mono">' + fmtNumber(user.recoveryCodesLeft) + '</dd>' +
        '<dt>TOTP xác nhận lúc</dt><dd class="mono">' + esc(fmtDate(user.totpConfirmedAt)) + '</dd>' +
        '<dt>Lần thao tác bởi admin</dt><dd class="mono">' + fmtNumber(user.auditEntries) + ' lần</dd>' +
      '</dl>';

    if (user.locked) {
      body +=
        '<div class="detail-section">' +
          '<h3>Trạng thái khóa</h3>' +
          '<div class="note">' +
            'Khóa lúc ' + esc(fmtDate(user.lockedAt)) + '<br>' +
            'Lý do: ' + esc(user.lockedReason || 'Không ghi rõ') +
          '</div>' +
        '</div>';
    }

    $('drawer-body').innerHTML = body;

    var actions = '';

    if (user.locked) {
      actions += '<button class="btn btn--primary" type="button" ' +
        'data-action="unlock">Mở khóa</button>';
    } else {
      actions += '<button class="btn btn--danger-outline" type="button" ' +
        'data-action="lock">Khóa tài khoản</button>';
    }

    actions +=
      '<button class="btn btn--outline" type="button" data-action="revoke">' +
        '<svg class="icon" aria-hidden="true"><use href="#i-sessions"></use></svg>' +
        'Thu hồi phiên</button>' +
      '<button class="btn btn--outline" type="button" data-action="totp">' +
        '<svg class="icon" aria-hidden="true"><use href="#i-key"></use></svg>' +
        'Đặt lại TOTP</button>' +
      '<button class="btn btn--ghost" type="button" data-action="delete">' +
        '<svg class="icon" aria-hidden="true"><use href="#i-trash"></use></svg>' +
        'Xóa vĩnh viễn</button>';

    $('drawer-actions').innerHTML = actions;

    var current = state.users.items.find(function (item) {
      return item.id === user.id;
    });

    if (current) {
      current.locked = user.locked;
      current.totpEnabled = user.totpEnabled;
      current.activeSessions = user.activeSessions;
      renderUsers();
    }
  }

  async function doLock(userId) {
    var value = await openModal({
      title: 'Khóa tài khoản',
      desc: 'Người dùng sẽ bị đăng xuất khỏi mọi thiết bị và không thể ' +
        'đăng nhập cho tới khi được mở khóa. Dữ liệu vẫn được giữ nguyên.',
      confirmLabel: 'Khóa tài khoản',
      danger: true,
      input: {
        label: 'Lý do khóa (không bắt buộc)',
        placeholder: 'Ví dụ: vi phạm điều khoản sử dụng',
        maxlength: 255
      }
    });

    if (value === null) return;

    try {
      var result = await api('/users/' + userId + '/lock', {
        method: 'POST',
        body: { reason: value.trim() || null }
      });
      toast(result.message, 'ok');
      await openUser(userId);
      await loadUsers();
    } catch (error) {
      toast(error.message, 'error');
    }
  }

  async function doUnlock(userId) {
    var confirmed = await openModal({
      title: 'Mở khóa tài khoản',
      desc: 'Người dùng sẽ có thể đăng nhập lại ngay sau khi mở khóa.',
      confirmLabel: 'Mở khóa'
    });

    if (confirmed === null) return;

    try {
      var result = await api('/users/' + userId + '/unlock', {
        method: 'POST'
      });
      toast(result.message, 'ok');
      await openUser(userId);
      await loadUsers();
    } catch (error) {
      toast(error.message, 'error');
    }
  }

  async function doRevokeSessions(userId) {
    var confirmed = await openModal({
      title: 'Thu hồi phiên đăng nhập',
      desc: 'Mọi thiết bị đang đăng nhập sẽ bị đăng xuất ngay lập tức. ' +
        'Người dùng cần đăng nhập lại.',
      confirmLabel: 'Thu hồi phiên'
    });

    if (confirmed === null) return;

    try {
      var result = await api('/users/' + userId + '/sessions/revoke', {
        method: 'POST'
      });
      toast(result.message, 'ok');
      await openUser(userId);
      await loadUsers();
    } catch (error) {
      toast(error.message, 'error');
    }
  }

  async function doResetTotp(userId) {
    var confirmed = await openModal({
      title: 'Đặt lại TOTP',
      desc: 'Mã xác thực hiện tại và toàn bộ mã khôi phục sẽ bị xóa. ' +
        'Người dùng phải thiết lập lại TOTP bằng ứng dụng xác thực.',
      confirmLabel: 'Đặt lại TOTP',
      danger: true
    });

    if (confirmed === null) return;

    try {
      var result = await api('/users/' + userId + '/totp/reset', {
        method: 'POST'
      });
      toast(result.message, 'ok');
      await openUser(userId);
      await loadUsers();
    } catch (error) {
      toast(error.message, 'error');
    }
  }

  async function doDelete(userId) {
    var user = state.users.items.find(function (item) {
      return item.id === userId;
    });

    var phone = user ? identity(user) : '';
    var hasPhone = !!(user && user.phoneNumber);

    var value = await openModal({
      title: 'Xóa vĩnh viễn tài khoản',
      desc: 'Hành động này không thể hoàn tác. Toàn bộ phiên đăng nhập, ' +
        'mã khôi phục và thông tin tài khoản sẽ bị xóa khỏi hệ thống.',
      confirmLabel: 'Xóa vĩnh viễn',
      danger: true,
      input: {
        label: hasPhone
          ? 'Nhập lại số điện thoại để xác nhận'
          : 'Nhập lại email để xác nhận',
        placeholder: phone || 'Thông tin định danh của tài khoản',
        requiredText: phone,
        hint: phone
          ? 'Nhập chính xác: ' + phone
          : 'Tài khoản này không có thông tin định danh, không thể xóa.'
      }
    });

    if (value === null) return;

    try {
      var result = await api('/users/' + userId + '/delete', {
        method: 'POST',
        body: { confirmPhoneNumber: value.trim() }
      });
      toast(result.message, 'ok');
      closeDrawer();
      await loadUsers();
    } catch (error) {
      toast(error.message, 'error');
    }
  }

  // ------------------------------------------------------------------
  // Nhat ky
  // ------------------------------------------------------------------

  async function loadAudit() {
    var tbody = $('audit-tbody');

    try {
      var data = await api(
        '/audit?page=' + state.audit.page + '&size=' + state.audit.size
      );

      state.audit.totalPages = Math.max(data.totalPages, 1);
      state.audit.totalElements = data.totalElements;

      if (!data.content.length) {
        tbody.innerHTML = emptyRow(
          5,
          'Chưa có thao tác nào',
          'Nhật ký sẽ xuất hiện khi bạn khóa, mở khóa hoặc xử lý tài khoản.'
        );
      } else {
        tbody.innerHTML = data.content.map(auditRow).join('');
      }

      $('audit-count').textContent =
        fmtNumber(data.totalElements) + ' bản ghi';

      $('audit-page-label').textContent =
        (state.audit.page + 1) + ' / ' + state.audit.totalPages;

      $('audit-prev').disabled = state.audit.page === 0;
      $('audit-next').disabled =
        state.audit.page + 1 >= state.audit.totalPages;
    } catch (error) {
      if (error.status === 401) return;
      tbody.innerHTML = emptyRow(5, 'Không tải được nhật ký', error.message);
    }
  }

  function auditRow(entry) {
    var tone = 'badge--neutral';

    if (/_(DELETED|REMOVED)$/.test(entry.action) && entry.action !== 'USER_DELETED') {
      tone = 'badge--danger';
    } else if (/_(CREATED|ADDED|UNBLOCKED)$/.test(entry.action)) {
      tone = 'badge--ok';
    } else if (/_UPDATED$/.test(entry.action)) {
      tone = 'badge--info';
    } else if (entry.action === 'USER_LOCKED' || entry.action === 'USER_DELETED') {
      tone = 'badge--danger';
    } else if (entry.action === 'USER_UNLOCKED') {
      tone = 'badge--ok';
    } else if (entry.action === 'TOTP_RESET') {
      tone = 'badge--warn';
    } else if (entry.action === 'SESSIONS_REVOKED') {
      tone = 'badge--info';
    }

    return '' +
      '<tr>' +
        '<td class="date">' + esc(fmtDate(entry.createdAt)) + '</td>' +
        '<td class="num">' + esc(entry.adminUsername) + '</td>' +
        '<td><span class="badge ' + tone + '">' +
          esc(entry.actionLabel || entry.action) + '</span></td>' +
        '<td class="num">' + esc(entry.targetPhone || '—') +
          (entry.targetUserId
            ? ' <span class="muted small">#' + entry.targetUserId + '</span>'
            : '') +
        '</td>' +
        '<td class="col-created">' + esc(entry.detail || '—') + '</td>' +
      '</tr>';
  }

  // ------------------------------------------------------------------
  // Drawer
  // ------------------------------------------------------------------

  function openDrawer() {
    $('drawer-scrim').hidden = false;
    $('drawer').hidden = false;
    document.body.style.overflow = 'hidden';
    $('drawer-close').focus();
  }

  function closeDrawer() {
    $('drawer-scrim').hidden = true;
    $('drawer').hidden = true;
    state.detailId = null;

    if ($('modal').hidden) {
      document.body.style.overflow = '';
    }

    if (state.lastFocused && state.lastFocused.focus) {
      state.lastFocused.focus();
    }
  }

  // ------------------------------------------------------------------
  // Modal
  // ------------------------------------------------------------------

  function openModal(config) {
    return new Promise(function (resolve) {
      var modal = $('modal');
      var field = $('modal-field');
      var input = $('modal-input');
      var error = $('modal-error');
      var confirm = $('modal-confirm');

      $('modal-title').textContent = config.title;
      $('modal-desc').textContent = config.desc || '';

      confirm.textContent = config.confirmLabel || 'Xác nhận';
      confirm.className = 'btn ' + (config.danger
        ? 'btn--danger'
        : 'btn--primary');

      error.hidden = true;
      input.value = '';

      if (config.input) {
        field.hidden = false;
        $('modal-label').textContent = config.input.label || '';
        input.placeholder = config.input.placeholder || '';
        input.maxLength = config.input.maxlength || 255;
        $('modal-hint').textContent = config.input.hint || '';
      } else {
        field.hidden = true;
      }

      state.lastFocused = document.activeElement;

      $('modal-scrim').hidden = false;
      modal.hidden = false;
      document.body.style.overflow = 'hidden';

      if (config.input) {
        input.focus();
      } else {
        confirm.focus();
      }

      function cleanup(result) {
        modal.hidden = true;
        $('modal-scrim').hidden = true;

        if ($('drawer').hidden) {
          document.body.style.overflow = '';
        }

        confirm.onclick = null;
        $('modal-cancel').onclick = null;
        modal.onkeydown = null;

        if (state.lastFocused && state.lastFocused.focus) {
          state.lastFocused.focus();
        }

        resolve(result);
      }

      function submit() {
        var value = config.input ? input.value.trim() : '';

        if (config.input && config.input.requiredText) {
          if (!value) {
            error.textContent = 'Vui lòng nhập số điện thoại để xác nhận.';
            error.hidden = false;
            input.focus();
            return;
          }
          if (value !== config.input.requiredText) {
            error.textContent = 'Số điện thoại không khớp. Kiểm tra lại.';
            error.hidden = false;
            input.select();
            return;
          }
        }

        cleanup(config.input ? input.value : '');
      }

      confirm.onclick = submit;
      $('modal-cancel').onclick = function () {
        cleanup(null);
      };

      modal.onkeydown = function (event) {
        if (event.key === 'Escape') {
          event.stopPropagation();
          cleanup(null);
        }
        if (event.key === 'Enter' && config.input) {
          event.preventDefault();
          submit();
        }
      };
    });
  }

  function closeModal() {
    $('modal').hidden = true;
    $('modal-scrim').hidden = true;

    if (window.StudyYAdmin && window.StudyYAdmin.closeForm) {
      window.StudyYAdmin.closeForm();
    }

    if ($('drawer').hidden) {
      document.body.style.overflow = '';
    }
  }

  // ------------------------------------------------------------------
  // Gan su kien
  // ------------------------------------------------------------------

  function bindEvents() {

    $('login-form').addEventListener('submit', handleLogin);

    $('toggle-password').addEventListener('click', function () {
      var input = $('login-password');
      var button = $('toggle-password');
      var showing = input.type === 'text';

      input.type = showing ? 'password' : 'text';
      button.setAttribute('aria-pressed', String(!showing));
      button.setAttribute(
        'aria-label',
        showing ? 'Hiện mật khẩu' : 'Ẩn mật khẩu'
      );
      button.querySelector('use')
        .setAttribute('href', showing ? '#i-eye' : '#i-eye-off');
      input.focus();
    });

    $('logout-btn').addEventListener('click', function () {
      logout(false);
    });

    document.querySelectorAll('.nav__item').forEach(function (button) {
      button.addEventListener('click', function () {
        setView(button.dataset.view);
      });
    });

    $('reload-btn').addEventListener('click', function () {
      if (state.view === 'dashboard') {
        loadStats();
      } else if (state.view === 'users') {
        loadUsers();
      } else if (extraViews[state.view]) {
        extraViews[state.view].load();
      } else {
        loadAudit();
      }
    });

    // Tim kiem co debounce
    var searchTimer = null;

    $('user-search').addEventListener('input', function (event) {
      clearTimeout(searchTimer);
      var value = event.target.value.trim();

      searchTimer = setTimeout(function () {
        state.users.q = value;
        state.users.page = 0;
        loadUsers();
      }, 300);
    });

    $('user-sort').addEventListener('change', function (event) {
      state.users.sort = event.target.value;
      state.users.page = 0;
      loadUsers();
    });

    document.querySelectorAll('.chip').forEach(function (chip) {
      chip.addEventListener('click', function () {
        document.querySelectorAll('.chip').forEach(function (other) {
          other.classList.remove('is-active');
        });
        chip.classList.add('is-active');
        state.users.status = chip.dataset.status;
        state.users.page = 0;
        loadUsers();
      });
    });

    $('prev-page').addEventListener('click', function () {
      if (state.users.page > 0) {
        state.users.page -= 1;
        loadUsers();
      }
    });

    $('next-page').addEventListener('click', function () {
      if (state.users.page + 1 < state.users.totalPages) {
        state.users.page += 1;
        loadUsers();
      }
    });

    $('audit-prev').addEventListener('click', function () {
      if (state.audit.page > 0) {
        state.audit.page -= 1;
        loadAudit();
      }
    });

    $('audit-next').addEventListener('click', function () {
      if (state.audit.page + 1 < state.audit.totalPages) {
        state.audit.page += 1;
        loadAudit();
      }
    });

    // Uy quyen su kien cho bang nguoi dung
    $('users-tbody').addEventListener('click', function (event) {
      var button = event.target.closest('[data-action]');
      if (!button) return;

      var id = Number(button.dataset.id);
      var action = button.dataset.action;

      if (action === 'detail') {
        openUser(id);
      } else if (action === 'lock') {
        doLock(id);
      } else if (action === 'unlock') {
        doUnlock(id);
      }
    });

    // Uy quyen su kien cho nut trong drawer
    $('drawer-actions').addEventListener('click', function (event) {
      var button = event.target.closest('[data-action]');
      if (!button || !state.detailId) return;

      var id = state.detailId;

      if (button.dataset.action === 'lock') {
        doLock(id);
      } else if (button.dataset.action === 'unlock') {
        doUnlock(id);
      } else if (button.dataset.action === 'revoke') {
        doRevokeSessions(id);
      } else if (button.dataset.action === 'totp') {
        doResetTotp(id);
      } else if (button.dataset.action === 'delete') {
        doDelete(id);
      }
    });

    $('drawer-close').addEventListener('click', closeDrawer);
    $('drawer-scrim').addEventListener('click', closeDrawer);
    $('modal-scrim').addEventListener('click', closeModal);

    document.querySelectorAll('[data-quick]').forEach(function (button) {
      button.addEventListener('click', function () {
        var target = button.dataset.quick;

        if (target === 'audit') {
          setView('audit');
          return;
        }

        state.users.status = target;
        state.users.page = 0;
        state.users.q = '';
        $('user-search').value = '';

        document.querySelectorAll('.chip').forEach(function (chip) {
          chip.classList.toggle('is-active', chip.dataset.status === target);
        });

        setView('users');
      });
    });

    document.addEventListener('keydown', function (event) {
      if (event.key !== 'Escape') return;

      if (!$('modal').hidden) {
        closeModal();
      } else if (!$('drawer').hidden) {
        closeDrawer();
      }
    });
  }

  // Giao dien cho content.js (flashcard / de / nhom)
  window.StudyYAdmin = {
    api: api,
    $: $,
    esc: esc,
    toast: toast,
    fmtDate: fmtDate,
    fmtNumber: fmtNumber,
    emptyRow: emptyRow,
    openModal: openModal,
    openDrawer: openDrawer,
    closeDrawer: closeDrawer,
    markUpdated: markUpdated,
    state: state,
    registerView: function (name, view) {
      extraViews[name] = view;
    }
  };

  // ------------------------------------------------------------------
  // Khoi dong
  // ------------------------------------------------------------------

  async function boot() {
    bindEvents();

    if (!state.token) {
      showLogin();
      return;
    }

    try {
      var me = await api('/me');
      state.username = me.username;
      localStorage.setItem(USER_KEY, me.username);
      showApp();
    } catch (error) {
      logout(error.status === 401);
    }
  }

  boot();
})();
