/* ==============================================================
   StudyY Admin - quan ly noi dung: bo flashcard, de kiem tra, nhom.
   Dung chung api/modal/drawer cua app.js qua window.StudyYAdmin.
   ============================================================== */

(function () {
  'use strict';

  var A = window.StudyYAdmin;
  var $ = A.$;
  var esc = A.esc;

  // ------------------------------------------------------------------
  // Cau hinh tung man
  // ------------------------------------------------------------------

  var KINDS = {
    flashcards: {
      path: '/flashcard-sets',
      meta: { title: 'Bộ flashcard', subtitle: 'Xem, thêm, sửa và xóa bộ thẻ của mọi người dùng' },
      noun: 'bộ flashcard',
      placeholder: 'Tìm theo tên hoặc mô tả bộ thẻ',
      cols: ['Bộ thẻ', 'Chủ sở hữu', 'Số thẻ', 'Hiển thị', 'Ngày tạo'],
      row: function (r) {
        return '<td><strong>' + esc(r.name) + '</strong>' +
          '<div class="muted small">' + esc(r.description || '') + '</div></td>' +
          '<td>' + owner(r.ownerName, r.userId) + '</td>' +
          '<td class="num">' + A.fmtNumber(r.cardCount) + '</td>' +
          '<td>' + (r.visibility === 'PUBLIC'
            ? '<span class="badge badge--ok">Công khai</span>'
            : '<span class="badge badge--neutral">Riêng tư</span>') + '</td>' +
          '<td class="date">' + esc(A.fmtDate(r.createdAt)) + '</td>';
      },
      label: function (r) { return r.name; }
    },
    tests: {
      path: '/tests',
      meta: { title: 'Đề kiểm tra', subtitle: 'Xem, thêm, sửa và xóa đề trắc nghiệm' },
      noun: 'đề',
      placeholder: 'Tìm theo tên đề, mã đề hoặc mô tả',
      cols: ['Đề', 'Chủ sở hữu', 'Câu hỏi', 'Trạng thái', 'Ngày tạo'],
      row: function (r) {
        return '<td><strong>' + esc(r.title) + '</strong>' +
          '<div class="muted small"><span class="num">' + esc(r.code) + '</span> · ' +
          Math.round(r.durationSeconds / 60) + ' phút</div></td>' +
          '<td>' + owner(r.ownerName, r.ownerUserId) + '</td>' +
          '<td class="num">' + A.fmtNumber(r.questionCount) + '</td>' +
          '<td>' + (r.status === 'PUBLISHED'
            ? '<span class="badge badge--ok">Đã xuất bản</span>'
            : '<span class="badge badge--warn">Nháp</span>') + '</td>' +
          '<td class="date">' + esc(A.fmtDate(r.createdAt)) + '</td>';
      },
      label: function (r) { return r.title; }
    },
    groups: {
      path: '/groups',
      meta: { title: 'Nhóm học', subtitle: 'Xem, thêm, sửa, xóa nhóm và quản lý thành viên' },
      noun: 'nhóm',
      placeholder: 'Tìm theo tên nhóm, mã mời hoặc mô tả',
      cols: ['Nhóm', 'Chủ nhóm', 'Thành viên', 'Bảo vệ', 'Ngày tạo'],
      row: function (r) {
        return '<td><strong>' + esc(r.name) + '</strong>' +
          '<div class="muted small"><span class="num">' + esc(r.code) + '</span> · ' +
          esc(r.description || '') + '</div></td>' +
          '<td>' + owner(r.ownerName, r.ownerUserId) + '</td>' +
          '<td class="num">' + A.fmtNumber(r.memberCount) + ' / ' + A.fmtNumber(r.maxMembers) + '</td>' +
          '<td>' + (r.hasPassword
            ? '<span class="badge badge--info">Có mật khẩu</span>'
            : '<span class="badge badge--neutral">Công khai</span>') + '</td>' +
          '<td class="date">' + esc(A.fmtDate(r.createdAt)) + '</td>';
      },
      label: function (r) { return r.name; }
    }
  };

  function owner(name, id) {
    return esc((name || '').trim() || 'Người dùng') +
      ' <span class="muted small">#' + esc(id) + '</span>';
  }

  var lists = {};

  // ------------------------------------------------------------------
  // Dung khung moi man: thanh cong cu + bang + phan trang
  // ------------------------------------------------------------------

  function build(kind) {
    var cfg = KINDS[kind];
    lists[kind] = { q: '', page: 0, size: 20, totalPages: 1, totalElements: 0, items: [] };

    $('view-' + kind).innerHTML =
      '<div class="toolbar">' +
        '<div class="search">' +
          '<svg class="icon" aria-hidden="true"><use href="#i-search"></use></svg>' +
          '<input type="search" id="' + kind + '-search" placeholder="' + esc(cfg.placeholder) + '"' +
            ' aria-label="Tìm ' + esc(cfg.noun) + '" autocomplete="off">' +
        '</div>' +
        '<button type="button" class="btn btn--primary" id="' + kind + '-add">' +
          '<svg class="icon" aria-hidden="true"><use href="#i-plus"></use></svg>' +
          'Thêm ' + esc(cfg.noun) +
        '</button>' +
      '</div>' +
      '<div class="card table-card">' +
        '<div class="table-scroll"><table class="table">' +
          '<caption class="visually-hidden">Danh sách ' + esc(cfg.noun) + '</caption>' +
          '<thead><tr>' +
            cfg.cols.map(function (c) { return '<th scope="col">' + esc(c) + '</th>'; }).join('') +
            '<th scope="col" class="col-actions"><span class="visually-hidden">Thao tác</span></th>' +
          '</tr></thead>' +
          '<tbody id="' + kind + '-tbody"></tbody>' +
        '</table></div>' +
        '<div class="table-foot">' +
          '<p class="muted small" id="' + kind + '-count">Đang tải…</p>' +
          '<div class="pager">' +
            '<button class="btn btn--ghost btn--icon" id="' + kind + '-prev" type="button" aria-label="Trang trước">' +
              '<svg class="icon" aria-hidden="true"><use href="#i-chevron-left"></use></svg></button>' +
            '<span class="pager__label" id="' + kind + '-page">1 / 1</span>' +
            '<button class="btn btn--ghost btn--icon" id="' + kind + '-next" type="button" aria-label="Trang sau">' +
              '<svg class="icon" aria-hidden="true"><use href="#i-chevron-right"></use></svg></button>' +
          '</div>' +
        '</div>' +
      '</div>';

    var timer = null;
    $(kind + '-search').addEventListener('input', function (event) {
      clearTimeout(timer);
      var value = event.target.value.trim();
      timer = setTimeout(function () {
        lists[kind].q = value;
        lists[kind].page = 0;
        load(kind);
      }, 300);
    });
    $(kind + '-add').addEventListener('click', function () { openCreate(kind); });
    $(kind + '-prev').addEventListener('click', function () {
      if (lists[kind].page > 0) { lists[kind].page -= 1; load(kind); }
    });
    $(kind + '-next').addEventListener('click', function () {
      if (lists[kind].page + 1 < lists[kind].totalPages) { lists[kind].page += 1; load(kind); }
    });
    $(kind + '-tbody').addEventListener('click', function (event) {
      var button = event.target.closest('[data-act]');
      if (!button) return;
      var id = Number(button.dataset.id);
      if (button.dataset.act === 'view') {
        openDetail(kind, id);
      } else if (button.dataset.act === 'edit') {
        openEdit(kind, id);
      } else if (button.dataset.act === 'delete') {
        removeItem(kind, id, button.dataset.label);
      }
    });

    A.registerView(kind, { meta: cfg.meta, load: function () { load(kind); } });
  }

  async function load(kind) {
    var cfg = KINDS[kind];
    var st = lists[kind];
    var tbody = $(kind + '-tbody');
    var params = new URLSearchParams({ page: String(st.page), size: String(st.size) });
    if (st.q) params.set('q', st.q);

    try {
      var data = await A.api(cfg.path + '?' + params.toString());
      st.items = data.content;
      st.totalPages = Math.max(data.totalPages, 1);
      st.totalElements = data.totalElements;

      if (!data.content.length) {
        tbody.innerHTML = A.emptyRow(cfg.cols.length + 1, 'Không có ' + cfg.noun,
          st.q ? 'Thử từ khóa khác.' : 'Chưa có dữ liệu. Bấm "Thêm ' + cfg.noun + '" để tạo.');
      } else {
        tbody.innerHTML = data.content.map(function (item) {
          var label = cfg.label(item);
          return '<tr>' + cfg.row(item) +
            '<td class="col-actions"><div class="row-actions">' +
              actionBtn('view', item.id, label, 'Xem chi tiết', 'i-eye') +
              actionBtn('edit', item.id, label, 'Sửa', 'i-edit') +
              actionBtn('delete', item.id, label, 'Xóa', 'i-trash') +
            '</div></td></tr>';
        }).join('');
      }

      var from = data.content.length ? st.page * st.size + 1 : 0;
      var to = st.page * st.size + data.content.length;
      $(kind + '-count').textContent = A.fmtNumber(st.totalElements) + ' ' + cfg.noun +
        ' · hiển thị ' + A.fmtNumber(from) + '–' + A.fmtNumber(to);
      $(kind + '-page').textContent = (st.page + 1) + ' / ' + st.totalPages;
      $(kind + '-prev').disabled = st.page === 0;
      $(kind + '-next').disabled = st.page + 1 >= st.totalPages;
      A.markUpdated();
    } catch (error) {
      if (error.status === 401) return;
      tbody.innerHTML = A.emptyRow(cfg.cols.length + 1, 'Không tải được danh sách', error.message);
    }
  }

  function actionBtn(act, id, label, title, icon) {
    return '<button class="icon-btn" type="button" data-act="' + act + '" data-id="' + id +
      '" data-label="' + esc(label) + '" title="' + title + '" aria-label="' + title + ' ' + esc(label) + '">' +
      '<svg class="icon" aria-hidden="true"><use href="#' + icon + '"></use></svg></button>';
  }

  function iconBtn(act, args, title, icon) {
    return '<button class="icon-btn" type="button" data-sub="' + act + '" ' + args +
      ' title="' + title + '" aria-label="' + title + '">' +
      '<svg class="icon" aria-hidden="true"><use href="#' + icon + '"></use></svg></button>';
  }

  // ------------------------------------------------------------------
  // Bieu mau them / sua (hop thoai rieng, nhieu truong)
  // ------------------------------------------------------------------

  var formState = null;

  function field(id, label, value, opts) {
    opts = opts || {};
    var attrs = ' id="f-' + id + '" name="' + id + '"' + (opts.max ? ' maxlength="' + opts.max + '"' : '') +
      (opts.placeholder ? ' placeholder="' + esc(opts.placeholder) + '"' : '');
    var control = opts.area
      ? '<textarea' + attrs + '>' + esc(value == null ? '' : value) + '</textarea>'
      : '<input type="' + (opts.type || 'text') + '"' + attrs + ' value="' + esc(value == null ? '' : value) + '">';
    return '<div class="field"><label for="f-' + id + '">' + esc(label) + '</label>' + control +
      (opts.hint ? '<p class="field-hint">' + esc(opts.hint) + '</p>' : '') + '</div>';
  }

  function selectField(id, label, value, options) {
    return '<div class="field"><label for="f-' + id + '">' + esc(label) + '</label>' +
      '<select id="f-' + id + '" name="' + id + '">' +
      options.map(function (o) {
        return '<option value="' + esc(o[0]) + '"' + (o[0] === value ? ' selected' : '') + '>' + esc(o[1]) + '</option>';
      }).join('') + '</select></div>';
  }

  function checkField(id, label, value) {
    return '<label class="check"><input type="checkbox" id="f-' + id + '"' + (value ? ' checked' : '') +
      '> ' + esc(label) + '</label>';
  }

  function val(id) {
    var node = $('f-' + id);
    return node ? node.value.trim() : '';
  }

  function checked(id) {
    var node = $('f-' + id);
    return !!(node && node.checked);
  }

  /** @param config {title, html, submitLabel, onSubmit: async () => void} */
  function openForm(config) {
    formState = config;
    $('form-title').textContent = config.title;
    $('form-body').innerHTML = config.html;
    $('form-submit').textContent = config.submitLabel || 'Lưu';
    $('form-submit').disabled = false;
    $('form-error').hidden = true;
    $('form-scrim').hidden = false;
    $('form-modal').hidden = false;
    document.body.style.overflow = 'hidden';
    var first = $('form-body').querySelector('input, textarea, select');
    if (first) first.focus();
  }

  function closeForm() {
    if (!formState) return;
    formState = null;
    $('form-modal').hidden = true;
    $('form-scrim').hidden = true;
    if ($('drawer').hidden && $('modal').hidden) {
      document.body.style.overflow = '';
    }
  }

  function formError(message) {
    $('form-error').textContent = message;
    $('form-error').hidden = false;
  }

  async function submitForm() {
    if (!formState) return;
    var button = $('form-submit');
    button.disabled = true;
    $('form-error').hidden = true;
    try {
      await formState.onSubmit();
      closeForm();
    } catch (error) {
      if (error.status === 401) return;
      formError(error.message || 'Không lưu được.');
      button.disabled = false;
    }
  }

  function required(id, label) {
    if (!val(id)) {
      $('f-' + id).focus();
      throw { message: 'Vui lòng nhập ' + label + '.' };
    }
  }

  function number(id, label, min, max) {
    var raw = val(id);
    var n = Number(raw);
    if (raw === '' || !isFinite(n) || n < min || (max != null && n > max) || Math.floor(n) !== n) {
      $('f-' + id).focus();
      throw { message: label + ' phải là số nguyên từ ' + min + (max != null ? ' đến ' + max : '') + '.' };
    }
    return n;
  }

  // ------------------------------------------------------------------
  // Them
  // ------------------------------------------------------------------

  function openCreate(kind) {
    if (kind === 'flashcards') {
      openForm({
        title: 'Thêm bộ flashcard',
        html: field('userId', 'ID chủ sở hữu', '', { type: 'number', hint: 'ID người dùng (xem ở màn Người dùng).' }) +
          field('name', 'Tên bộ thẻ', '', { max: 200 }) +
          field('description', 'Mô tả', '', { area: true, max: 2000 }) +
          selectField('visibility', 'Hiển thị', 'PUBLIC', [['PUBLIC', 'Công khai'], ['PRIVATE', 'Riêng tư']]) +
          field('cards', 'Các thẻ (tùy chọn)', '', {
            area: true,
            placeholder: 'Mỗi dòng một thẻ: thuật ngữ | định nghĩa',
            hint: 'Có thể thêm thẻ sau trong màn chi tiết.'
          }),
        onSubmit: async function () {
          var userId = number('userId', 'ID chủ sở hữu', 1);
          required('name', 'tên bộ thẻ');
          var cards = parseCards(val('cards'));
          var detail = await A.api('/flashcard-sets', {
            method: 'POST',
            body: { userId: userId, name: val('name'), description: val('description'),
              visibility: val('visibility'), cards: cards }
          });
          A.toast('Đã tạo bộ flashcard', 'ok');
          load('flashcards');
          return detail;
        }
      });
    } else if (kind === 'tests') {
      openForm({
        title: 'Thêm đề kiểm tra',
        html: field('ownerUserId', 'ID chủ sở hữu', '', { type: 'number', hint: 'ID người dùng (xem ở màn Người dùng).' }) +
          field('title', 'Tên đề', '', { max: 200 }) +
          field('description', 'Mô tả', '', { area: true, max: 2000 }) +
          field('minutes', 'Thời gian làm bài (phút)', '30', { type: 'number' }) +
          checkField('shuffleQuestions', 'Xáo trộn câu hỏi', false) +
          checkField('shuffleAnswers', 'Xáo trộn đáp án', false) +
          checkField('showResults', 'Cho xem kết quả sau khi nộp', true),
        onSubmit: async function () {
          var owner = number('ownerUserId', 'ID chủ sở hữu', 1);
          required('title', 'tên đề');
          required('description', 'mô tả');
          var minutes = number('minutes', 'Thời gian', 1, 1440);
          await A.api('/tests', {
            method: 'POST',
            body: { ownerUserId: owner, title: val('title'), description: val('description'),
              durationSeconds: minutes * 60, shuffleQuestions: checked('shuffleQuestions'),
              shuffleAnswers: checked('shuffleAnswers'), showResults: checked('showResults') }
          });
          A.toast('Đã tạo đề (nháp). Thêm câu hỏi trong màn chi tiết.', 'ok');
          load('tests');
        }
      });
    } else {
      openForm({
        title: 'Thêm nhóm',
        html: field('ownerUserId', 'ID chủ nhóm', '', { type: 'number', hint: 'ID người dùng, sẽ là thành viên đầu tiên (chủ nhóm).' }) +
          field('name', 'Tên nhóm', '', { max: 100 }) +
          field('description', 'Mô tả', '', { area: true, max: 500 }) +
          field('maxMembers', 'Số thành viên tối đa', '50', { type: 'number' }) +
          field('password', 'Mật khẩu nhóm (tùy chọn)', '', { max: 50, hint: 'Để trống nếu nhóm công khai.' }),
        onSubmit: async function () {
          var owner = number('ownerUserId', 'ID chủ nhóm', 1);
          required('name', 'tên nhóm');
          var max = number('maxMembers', 'Số thành viên tối đa', 2, 500);
          await A.api('/groups', {
            method: 'POST',
            body: { ownerUserId: owner, name: val('name'), description: val('description'),
              maxMembers: max, password: val('password') }
          });
          A.toast('Đã tạo nhóm', 'ok');
          load('groups');
        }
      });
    }
  }

  function parseCards(text) {
    var cards = [];
    text.split('\n').forEach(function (line, i) {
      line = line.trim();
      if (!line) return;
      var cut = line.indexOf('|');
      if (cut < 1 || !line.slice(cut + 1).trim()) {
        throw { message: 'Dòng ' + (i + 1) + ' sai dạng. Dùng: thuật ngữ | định nghĩa.' };
      }
      cards.push({ term: line.slice(0, cut).trim(), definition: line.slice(cut + 1).trim() });
    });
    return cards;
  }

  // ------------------------------------------------------------------
  // Sua
  // ------------------------------------------------------------------

  async function openEdit(kind, id) {
    var data;
    try {
      data = await A.api(KINDS[kind].path + '/' + id);
    } catch (error) {
      if (error.status !== 401) A.toast(error.message, 'error');
      return;
    }
    if (kind === 'flashcards') {
      var set = data.set;
      openForm({
        title: 'Sửa bộ flashcard #' + id,
        html: field('name', 'Tên bộ thẻ', set.name, { max: 200 }) +
          field('description', 'Mô tả', set.description, { area: true, max: 2000 }) +
          selectField('visibility', 'Hiển thị', set.visibility, [['PUBLIC', 'Công khai'], ['PRIVATE', 'Riêng tư']]),
        onSubmit: async function () {
          required('name', 'tên bộ thẻ');
          await A.api('/flashcard-sets/' + id, {
            method: 'PUT',
            body: { name: val('name'), description: val('description'), visibility: val('visibility') }
          });
          A.toast('Đã lưu', 'ok');
          load('flashcards');
          refreshDrawer('flashcards', id);
        }
      });
    } else if (kind === 'tests') {
      var t = data.test;
      openForm({
        title: 'Sửa đề #' + id,
        html: field('title', 'Tên đề', t.title, { max: 200 }) +
          field('description', 'Mô tả', t.description, { area: true, max: 2000 }) +
          field('minutes', 'Thời gian làm bài (phút)', Math.round(t.durationSeconds / 60), { type: 'number' }) +
          selectField('status', 'Trạng thái', t.status, [['DRAFT', 'Nháp'], ['PUBLISHED', 'Đã xuất bản']]) +
          checkField('shuffleQuestions', 'Xáo trộn câu hỏi', t.shuffleQuestions) +
          checkField('shuffleAnswers', 'Xáo trộn đáp án', t.shuffleAnswers) +
          checkField('showResults', 'Cho xem kết quả sau khi nộp', t.showResults),
        onSubmit: async function () {
          required('title', 'tên đề');
          required('description', 'mô tả');
          var minutes = number('minutes', 'Thời gian', 1, 1440);
          await A.api('/tests/' + id, {
            method: 'PUT',
            body: { title: val('title'), description: val('description'), durationSeconds: minutes * 60,
              status: val('status'), shuffleQuestions: checked('shuffleQuestions'),
              shuffleAnswers: checked('shuffleAnswers'), showResults: checked('showResults') }
          });
          A.toast('Đã lưu', 'ok');
          load('tests');
          refreshDrawer('tests', id);
        }
      });
    } else {
      var g = data.group;
      openForm({
        title: 'Sửa nhóm #' + id,
        html: field('name', 'Tên nhóm', g.name, { max: 100 }) +
          field('description', 'Mô tả', g.description, { area: true, max: 500 }) +
          field('maxMembers', 'Số thành viên tối đa', g.maxMembers, { type: 'number',
            hint: 'Hiện có ' + g.memberCount + ' thành viên.' }) +
          field('password', 'Mật khẩu mới (tùy chọn)', '', { max: 50,
            hint: g.hasPassword ? 'Nhóm đang có mật khẩu. Để trống để giữ nguyên.' : 'Để trống nếu không đặt mật khẩu.' }) +
          (g.hasPassword ? checkField('clearPassword', 'Bỏ mật khẩu nhóm', false) : ''),
        onSubmit: async function () {
          required('name', 'tên nhóm');
          var max = number('maxMembers', 'Số thành viên tối đa', 2, 500);
          await A.api('/groups/' + id, {
            method: 'PUT',
            body: { name: val('name'), description: val('description'), maxMembers: max,
              password: val('password'), clearPassword: checked('clearPassword') }
          });
          A.toast('Đã lưu', 'ok');
          load('groups');
          refreshDrawer('groups', id);
        }
      });
    }
  }

  // ------------------------------------------------------------------
  // Xoa
  // ------------------------------------------------------------------

  async function removeItem(kind, id, label) {
    var cfg = KINDS[kind];
    var ok = await A.openModal({
      title: 'Xóa ' + cfg.noun + '?',
      desc: '"' + label + '" sẽ bị xóa' + (kind === 'tests'
        ? ' (ẩn khỏi danh sách, giữ lịch sử bài làm).'
        : ' cùng toàn bộ dữ liệu liên quan. Không hoàn tác được.'),
      confirmLabel: 'Xóa',
      danger: true
    });
    if (ok === null) return;
    try {
      await A.api(cfg.path + '/' + id, { method: 'DELETE' });
      A.toast('Đã xóa ' + cfg.noun, 'ok');
      if (detail && detail.kind === kind && detail.id === id && !$('drawer').hidden) A.closeDrawer();
      load(kind);
    } catch (error) {
      if (error.status !== 401) A.toast(error.message, 'error');
    }
  }

  // ------------------------------------------------------------------
  // Chi tiet (drawer)
  // ------------------------------------------------------------------

  var detail = null;

  async function openDetail(kind, id) {
    detail = { kind: kind, id: id };
    A.state.lastFocused = document.activeElement;
    $('drawer-title').textContent = 'Đang tải…';
    $('drawer-subtitle').textContent = '';
    $('drawer-body').innerHTML = '<div class="skeleton"></div>';
    $('drawer-actions').innerHTML = '';
    A.openDrawer();
    await refreshDrawer(kind, id);
  }

  async function refreshDrawer(kind, id) {
    if (!detail || detail.kind !== kind || detail.id !== id || $('drawer').hidden) return;
    try {
      var data = await A.api(KINDS[kind].path + '/' + id);
      renderDetail(kind, id, data);
    } catch (error) {
      if (error.status === 401) return;
      $('drawer-title').textContent = 'Không tải được';
      $('drawer-body').innerHTML = '<p class="form-error">' + esc(error.message) + '</p>';
    }
  }

  function renderDetail(kind, id, data) {
    var body = $('drawer-body');
    var actions = $('drawer-actions');
    actions.innerHTML = '';
    if (kind === 'flashcards') {
      var s = data.set;
      $('drawer-title').textContent = s.name;
      $('drawer-subtitle').textContent = 'Bộ flashcard #' + s.id;
      body.innerHTML = '<dl class="detail-list">' +
        '<dt>Chủ sở hữu</dt><dd>' + owner(s.ownerName, s.userId) + '</dd>' +
        '<dt>Mô tả</dt><dd>' + esc(s.description || '—') + '</dd>' +
        '<dt>Hiển thị</dt><dd>' + (s.visibility === 'PUBLIC' ? 'Công khai' : 'Riêng tư') + '</dd>' +
        '<dt>Tạo lúc</dt><dd>' + esc(A.fmtDate(s.createdAt)) + '</dd></dl>' +
        '<div class="detail-section"><h3>Thẻ (' + data.cards.length + ')</h3>' +
        '<ul class="mini-list">' + (data.cards.length ? data.cards.map(function (c) {
          return '<li class="mini-item"><div class="mini-item__body"><strong>' + esc(c.term) +
            '</strong><small>' + esc(c.definition) + '</small></div><div class="row-actions">' +
            iconBtn('card-edit', 'data-card="' + c.id + '"', 'Sửa thẻ', 'i-edit') +
            iconBtn('card-del', 'data-card="' + c.id + '"', 'Xóa thẻ', 'i-trash') + '</div></li>';
        }).join('') : '<li class="muted small">Bộ này chưa có thẻ.</li>') + '</ul></div>';
      actions.innerHTML = '<button class="btn btn--primary" type="button" data-sub="card-add">' +
        '<svg class="icon" aria-hidden="true"><use href="#i-plus"></use></svg>Thêm thẻ</button>' +
        '<button class="btn btn--outline" type="button" data-sub="edit">Sửa bộ thẻ</button>';
      body._cards = data.cards;
    } else if (kind === 'tests') {
      var t = data.test;
      $('drawer-title').textContent = t.title;
      $('drawer-subtitle').textContent = 'Đề #' + t.id + ' · mã ' + t.code;
      body.innerHTML = '<dl class="detail-list">' +
        '<dt>Chủ sở hữu</dt><dd>' + owner(t.ownerName, t.ownerUserId) + '</dd>' +
        '<dt>Mô tả</dt><dd>' + esc(t.description) + '</dd>' +
        '<dt>Thời gian</dt><dd>' + Math.round(t.durationSeconds / 60) + ' phút</dd>' +
        '<dt>Trạng thái</dt><dd>' + (t.status === 'PUBLISHED' ? 'Đã xuất bản' : 'Nháp') + '</dd>' +
        '<dt>Tạo lúc</dt><dd>' + esc(A.fmtDate(t.createdAt)) + '</dd></dl>' +
        '<div class="detail-section"><h3>Câu hỏi (' + data.questions.length + ')</h3>' +
        '<ul class="mini-list">' + (data.questions.length ? data.questions.map(function (q) {
          return '<li class="mini-item"><div class="mini-item__body"><strong>' + q.order + '. ' + esc(q.content) +
            '</strong>' + q.options.map(function (o) {
              return '<small class="' + (o.correct ? 'is-correct' : '') + '">' + (o.correct ? '✔ ' : '• ') +
                esc(o.content) + '</small>';
            }).join('') + '</div><div class="row-actions">' +
            iconBtn('q-edit', 'data-q="' + q.id + '"', 'Sửa câu hỏi', 'i-edit') +
            iconBtn('q-del', 'data-q="' + q.id + '"', 'Xóa câu hỏi', 'i-trash') + '</div></li>';
        }).join('') : '<li class="muted small">Đề này chưa có câu hỏi.</li>') + '</ul></div>';
      actions.innerHTML = '<button class="btn btn--primary" type="button" data-sub="q-add">' +
        '<svg class="icon" aria-hidden="true"><use href="#i-plus"></use></svg>Thêm câu hỏi</button>' +
        '<button class="btn btn--outline" type="button" data-sub="edit">Sửa đề</button>';
      body._questions = data.questions;
    } else {
      var g = data.group;
      $('drawer-title').textContent = g.name;
      $('drawer-subtitle').textContent = 'Nhóm #' + g.id + ' · mã ' + g.code;
      body.innerHTML = '<dl class="detail-list">' +
        '<dt>Chủ nhóm</dt><dd>' + owner(g.ownerName, g.ownerUserId) + '</dd>' +
        '<dt>Mô tả</dt><dd>' + esc(g.description || '—') + '</dd>' +
        '<dt>Thành viên</dt><dd>' + g.memberCount + ' / ' + g.maxMembers + '</dd>' +
        '<dt>Mật khẩu</dt><dd>' + (g.hasPassword ? 'Có' : 'Không') + '</dd>' +
        '<dt>Tạo lúc</dt><dd>' + esc(A.fmtDate(g.createdAt)) + '</dd></dl>' +
        '<div class="detail-section"><h3>Thành viên (' + data.members.length + ')</h3>' +
        '<ul class="mini-list">' + (data.members.length ? data.members.map(function (m) {
          return '<li class="mini-item"><div class="mini-item__body"><strong>' + esc(m.displayName) +
            '</strong> <span class="badge ' + (m.role === 'OWNER' ? 'badge--ok' : 'badge--neutral') + '">' +
            (m.role === 'OWNER' ? 'Chủ nhóm' : 'Thành viên') + '</span><small>#' + m.userId +
            ' · vào ' + esc(A.fmtDate(m.joinedAt)) + '</small></div>' +
            (m.role === 'OWNER' ? '' : '<div class="row-actions">' +
              iconBtn('member-del', 'data-user="' + m.userId + '" data-name="' + esc(m.displayName) + '"',
                'Xóa khỏi nhóm', 'i-trash') + '</div>') + '</li>';
        }).join('') : '<li class="muted small">Chưa có thành viên.</li>') + '</ul></div>' +
        '<div class="detail-section"><h3>Danh sách chặn (' + data.blocks.length + ')</h3>' +
        '<ul class="mini-list">' + (data.blocks.length ? data.blocks.map(function (b) {
          return '<li class="mini-item"><div class="mini-item__body"><strong>' + esc(b.userName) +
            '</strong><small>#' + b.userId + ' · chặn ' + esc(A.fmtDate(b.blockedAt)) + '</small></div>' +
            '<div class="row-actions">' + iconBtn('unblock', 'data-user="' + b.userId + '" data-name="' +
              esc(b.userName) + '"', 'Bỏ chặn', 'i-unlock') + '</div></li>';
        }).join('') : '<li class="muted small">Không có ai bị chặn.</li>') + '</ul></div>';
      actions.innerHTML = '<button class="btn btn--outline" type="button" data-sub="edit">Sửa nhóm</button>';
    }
  }

  // ------------------------------------------------------------------
  // Thao tac con trong drawer (the, cau hoi, thanh vien, chan)
  // ------------------------------------------------------------------

  function onSub(event) {
    var button = event.target.closest('[data-sub]');
    if (!button || !detail) return;
    var act = button.dataset.sub;
    var kind = detail.kind;
    var id = detail.id;
    var body = $('drawer-body');

    if (act === 'edit') {
      openEdit(kind, id);
    } else if (act === 'card-add') {
      cardForm(id, null);
    } else if (act === 'card-edit') {
      cardForm(id, (body._cards || []).filter(function (c) { return c.id === Number(button.dataset.card); })[0]);
    } else if (act === 'card-del') {
      subDelete('Xóa thẻ này?', '/flashcard-sets/' + id + '/cards/' + button.dataset.card, kind, id);
    } else if (act === 'q-add') {
      questionForm(id, null);
    } else if (act === 'q-edit') {
      questionForm(id, (body._questions || []).filter(function (q) { return q.id === Number(button.dataset.q); })[0]);
    } else if (act === 'q-del') {
      subDelete('Xóa câu hỏi này?', '/tests/' + id + '/questions/' + button.dataset.q, kind, id);
    } else if (act === 'member-del') {
      subDelete('Xóa "' + button.dataset.name + '" khỏi nhóm?',
        '/groups/' + id + '/members/' + button.dataset.user, kind, id, 'Xóa khỏi nhóm');
    } else if (act === 'unblock') {
      subDelete('Bỏ chặn "' + button.dataset.name + '"? Họ có thể vào lại nhóm.',
        '/groups/' + id + '/blocks/' + button.dataset.user, kind, id, 'Bỏ chặn');
    }
  }

  async function subDelete(title, path, kind, id, confirmLabel) {
    var ok = await A.openModal({ title: title, desc: '', confirmLabel: confirmLabel || 'Xóa', danger: true });
    if (ok === null) return;
    try {
      await A.api(path, { method: 'DELETE' });
      A.toast('Đã cập nhật', 'ok');
      load(kind);
      refreshDrawer(kind, id);
    } catch (error) {
      if (error.status !== 401) A.toast(error.message, 'error');
    }
  }

  function cardForm(setId, card) {
    openForm({
      title: card ? 'Sửa thẻ' : 'Thêm thẻ',
      html: field('term', 'Thuật ngữ (mặt trước)', card ? card.term : '', { max: 500 }) +
        field('definition', 'Định nghĩa (mặt sau)', card ? card.definition : '', { area: true, max: 2000 }),
      onSubmit: async function () {
        required('term', 'thuật ngữ');
        required('definition', 'định nghĩa');
        await A.api('/flashcard-sets/' + setId + '/cards' + (card ? '/' + card.id : ''), {
          method: card ? 'PUT' : 'POST',
          body: { term: val('term'), definition: val('definition') }
        });
        A.toast('Đã lưu thẻ', 'ok');
        load('flashcards');
        refreshDrawer('flashcards', setId);
      }
    });
  }

  function optionRow(index, text, correct, group) {
    return '<div class="option-row">' +
      '<input type="radio" name="correct-' + group + '" value="' + index + '"' + (correct ? ' checked' : '') +
      ' aria-label="Đáp án đúng">' +
      '<input type="text" class="opt-text" data-index="' + index + '" value="' + esc(text) +
      '" placeholder="Đáp án ' + (index + 1) + '" aria-label="Đáp án ' + (index + 1) + '"></div>';
  }

  function questionForm(testId, question) {
    var options = question ? question.options.map(function (o) { return { text: o.content, correct: o.correct }; })
      : [{ text: '', correct: true }, { text: '', correct: false }, { text: '', correct: false }, { text: '', correct: false }];
    var group = 'q' + Date.now();
    openForm({
      title: question ? 'Sửa câu hỏi' : 'Thêm câu hỏi',
      html: field('content', 'Nội dung câu hỏi', question ? question.content : '', { area: true }) +
        '<div class="field"><label>Đáp án (chọn nút tròn ở đáp án đúng; để trống các ô không dùng, cần ít nhất 2)</label>' +
        '<div class="options-editor">' + options.map(function (o, i) {
          return optionRow(i, o.text, o.correct, group);
        }).join('') + '</div></div>',
      onSubmit: async function () {
        required('content', 'nội dung câu hỏi');
        var picked = $('form-body').querySelector('input[type="radio"]:checked');
        var texts = $('form-body').querySelectorAll('.opt-text');
        var list = [];
        var correctIndex = picked ? Number(picked.value) : -1;
        var correctPresent = false;
        texts.forEach(function (input, i) {
          var text = input.value.trim();
          if (!text) return;
          var isCorrect = i === correctIndex;
          correctPresent = correctPresent || isCorrect;
          list.push({ content: text, correct: isCorrect });
        });
        if (list.length < 2) throw { message: 'Cần ít nhất 2 đáp án.' };
        if (!correctPresent) throw { message: 'Hãy chọn một đáp án đúng (và đáp án đó phải có nội dung).' };
        await A.api('/tests/' + testId + '/questions' + (question ? '/' + question.id : ''), {
          method: question ? 'PUT' : 'POST',
          body: { content: val('content'), options: list }
        });
        A.toast('Đã lưu câu hỏi', 'ok');
        load('tests');
        refreshDrawer('tests', testId);
      }
    });
  }

  // ------------------------------------------------------------------
  // Khoi tao
  // ------------------------------------------------------------------

  A.closeForm = closeForm;

  Object.keys(KINDS).forEach(build);

  $('drawer-actions').addEventListener('click', onSub);
  $('drawer-body').addEventListener('click', onSub);
  $('form-submit').addEventListener('click', submitForm);
  $('form-cancel').addEventListener('click', closeForm);
  $('form-scrim').addEventListener('click', closeForm);
  $('form-modal').addEventListener('keydown', function (event) {
    if (event.key === 'Escape') {
      event.stopPropagation();
      closeForm();
    } else if (event.key === 'Enter' && event.target.tagName === 'INPUT' && event.target.type !== 'checkbox') {
      event.preventDefault();
      submitForm();
    }
  });

  // Dong drawer thi quen chi tiet dang mo (de khong lam moi nham).
  $('drawer-close').addEventListener('click', function () { detail = null; });
  $('drawer-scrim').addEventListener('click', function () { detail = null; });
})();
