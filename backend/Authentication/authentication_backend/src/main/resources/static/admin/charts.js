/* =====================================================================
   StudyY Admin - bieu do tong quan (SVG thuan, khong thu vien ngoai).
   Dung chung api/esc cua app.js qua window.StudyYAdmin.
   ===================================================================== */
(function () {
  'use strict';

  var A = window.StudyYAdmin;
  var esc = A.esc;
  var SVG = 'http://www.w3.org/2000/svg';
  var COLORS = ['#22C55E', '#38BDF8', '#F59E0B', '#A78BFA', '#F472B6', '#94A3B8'];
  var LABELS = {
    PUBLIC: 'Công khai', PRIVATE: 'Riêng tư',
    DRAFT: 'Nháp', PUBLISHED: 'Đã đăng', ARCHIVED: 'Lưu trữ',
    MASTERED: 'Đã thuộc', REVIEW: 'Cần ôn',
    FLASHCARD: 'Flashcard', TEST: 'Luyện đề', GROUP_STUDY: 'Học nhóm', OUTSIDE_STUDY: 'Ngoài app'
  };

  function label(key) {
    return LABELS[key] || key;
  }

  function fmt(n) {
    return A.fmtNumber(n);
  }

  function sum(values) {
    return values.reduce(function (a, b) { return a + b; }, 0);
  }

  function empty(text) {
    return '<p class="chart-empty">' + esc(text || 'Chưa có dữ liệu') + '</p>';
  }

  function legend(items, total) {
    return '<ul class="legend">' + items.map(function (it, i) {
      var pct = total ? Math.round((it.value / total) * 100) : 0;
      return '<li><span class="legend__dot" style="background:' + COLORS[i % COLORS.length] + '"></span>' +
        '<span class="legend__name">' + esc(it.name) + '</span>' +
        '<span class="legend__val">' + fmt(it.value) + ' <small>(' + pct + '%)</small></span></li>';
    }).join('') + '</ul>';
  }

  /** Bieu do tron / vanh khuyen (donut = true). Items: [{name, value}]. */
  function pie(items, options) {
    options = options || {};
    var data = items.filter(function (it) { return it.value > 0; });
    var total = sum(data.map(function (it) { return it.value; }));
    if (!total) return empty();

    var size = 160;
    var r = size / 2 - 4;
    var cx = size / 2;
    var angle = -Math.PI / 2;
    var paths = '';

    if (data.length === 1) {
      paths = '<circle cx="' + cx + '" cy="' + cx + '" r="' + r + '" fill="' + COLORS[0] + '"></circle>';
    } else {
      data.forEach(function (it, i) {
        var slice = (it.value / total) * Math.PI * 2;
        var x1 = cx + r * Math.cos(angle);
        var y1 = cx + r * Math.sin(angle);
        angle += slice;
        var x2 = cx + r * Math.cos(angle);
        var y2 = cx + r * Math.sin(angle);
        var large = slice > Math.PI ? 1 : 0;
        paths += '<path d="M' + cx + ' ' + cx + ' L' + x1.toFixed(2) + ' ' + y1.toFixed(2) + ' A' + r + ' ' + r +
          ' 0 ' + large + ' 1 ' + x2.toFixed(2) + ' ' + y2.toFixed(2) + ' Z" fill="' + COLORS[i % COLORS.length] +
          '"><title>' + esc(it.name) + ': ' + fmt(it.value) + '</title></path>';
      });
    }
    var hole = options.donut
      ? '<circle cx="' + cx + '" cy="' + cx + '" r="' + (r * 0.58) + '" class="donut-hole"></circle>' +
        '<text x="' + cx + '" y="' + (cx - 2) + '" text-anchor="middle" class="donut-total">' + fmt(total) + '</text>' +
        '<text x="' + cx + '" y="' + (cx + 14) + '" text-anchor="middle" class="donut-sub">' + esc(options.centerLabel || 'tổng') + '</text>'
      : '';
    return '<div class="pie-wrap"><svg viewBox="0 0 ' + size + ' ' + size + '" class="pie" role="img" aria-label="' +
      esc(options.title || 'Biểu đồ tròn') + '">' + paths + hole + '</svg>' + legend(data, total) + '</div>';
  }

  /** Bieu do cot doc. Items: [{name, value}]. */
  function bars(items, options) {
    options = options || {};
    if (!items.length || !sum(items.map(function (it) { return it.value; }))) return empty();
    var w = 360;
    var h = 170;
    var pad = { l: 8, r: 8, t: 14, b: 28 };
    var max = Math.max.apply(null, items.map(function (it) { return it.value; }));
    var slot = (w - pad.l - pad.r) / items.length;
    var bw = Math.min(46, slot * 0.62);
    var out = '<svg viewBox="0 0 ' + w + ' ' + h + '" class="chart" role="img" aria-label="' + esc(options.title || 'Biểu đồ cột') + '">';
    out += '<line x1="' + pad.l + '" y1="' + (h - pad.b) + '" x2="' + (w - pad.r) + '" y2="' + (h - pad.b) + '" class="axis"></line>';
    items.forEach(function (it, i) {
      var bh = max ? ((h - pad.t - pad.b) * it.value) / max : 0;
      var x = pad.l + slot * i + (slot - bw) / 2;
      var y = h - pad.b - bh;
      out += '<rect x="' + x.toFixed(1) + '" y="' + y.toFixed(1) + '" width="' + bw.toFixed(1) + '" height="' + bh.toFixed(1) +
        '" rx="3" fill="' + (options.color || COLORS[i % COLORS.length]) + '"><title>' + esc(it.name) + ': ' + fmt(it.value) + '</title></rect>';
      if (it.value > 0) {
        out += '<text x="' + (x + bw / 2).toFixed(1) + '" y="' + (y - 4).toFixed(1) + '" text-anchor="middle" class="chart-val">' + fmt(it.value) + '</text>';
      }
      out += '<text x="' + (x + bw / 2).toFixed(1) + '" y="' + (h - 10) + '" text-anchor="middle" class="chart-lab">' + esc(it.name) + '</text>';
    });
    return out + '</svg>';
  }

  /** Bieu do duong co vung to. labels: [] ; series: [{name, color, values}]. */
  function lines(labels, series, options) {
    options = options || {};
    var all = [];
    series.forEach(function (s) { all = all.concat(s.values); });
    if (!labels.length || !sum(all)) return empty();
    var w = 520;
    var h = 190;
    var pad = { l: 34, r: 12, t: 12, b: 26 };
    var max = Math.max(1, Math.max.apply(null, all));
    var step = labels.length > 1 ? (w - pad.l - pad.r) / (labels.length - 1) : 0;

    function px(i) { return pad.l + step * i; }
    function py(v) { return h - pad.b - ((h - pad.t - pad.b) * v) / max; }

    var out = '<svg viewBox="0 0 ' + w + ' ' + h + '" class="chart chart--line" role="img" aria-label="' + esc(options.title || 'Biểu đồ đường') + '">';
    for (var g = 0; g <= 4; g++) {
      var gv = (max * g) / 4;
      var gy = py(gv);
      out += '<line x1="' + pad.l + '" y1="' + gy.toFixed(1) + '" x2="' + (w - pad.r) + '" y2="' + gy.toFixed(1) + '" class="grid"></line>' +
        '<text x="' + (pad.l - 6) + '" y="' + (gy + 3).toFixed(1) + '" text-anchor="end" class="chart-lab">' + fmt(Math.round(gv)) + '</text>';
    }
    labels.forEach(function (text, i) {
      if (i % 2 === 0 || labels.length <= 7) {
        out += '<text x="' + px(i).toFixed(1) + '" y="' + (h - 8) + '" text-anchor="middle" class="chart-lab">' + esc(text) + '</text>';
      }
    });
    series.forEach(function (s) {
      var points = s.values.map(function (v, i) { return px(i).toFixed(1) + ',' + py(v).toFixed(1); });
      var area = 'M' + px(0).toFixed(1) + ',' + py(0).toFixed(1) + ' L' + points.join(' L') +
        ' L' + px(s.values.length - 1).toFixed(1) + ',' + py(0).toFixed(1) + ' Z';
      out += '<path d="' + area + '" fill="' + s.color + '" opacity=".12"></path>' +
        '<polyline points="' + points.join(' ') + '" fill="none" stroke="' + s.color + '" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"></polyline>';
      s.values.forEach(function (v, i) {
        out += '<circle cx="' + px(i).toFixed(1) + '" cy="' + py(v).toFixed(1) + '" r="3" fill="' + s.color +
          '"><title>' + esc(s.name) + ' ' + esc(labels[i]) + ': ' + fmt(v) + '</title></circle>';
      });
    });
    out += '</svg><ul class="legend legend--row">' + series.map(function (s) {
      return '<li><span class="legend__dot" style="background:' + s.color + '"></span>' + esc(s.name) + '</li>';
    }).join('') + '</ul>';
    return out;
  }

  /** Xep hang ngang (top de / top nhom). */
  function ranking(rows, unit) {
    if (!rows.length) return empty();
    var max = Math.max.apply(null, rows.map(function (r) { return r.value; })) || 1;
    return '<ol class="rank">' + rows.map(function (r) {
      return '<li><div class="rank__head"><span class="rank__name" title="' + esc(r.name) + '">' + esc(r.name) +
        '</span><span class="rank__val">' + fmt(r.value) + ' ' + esc(unit) + '</span></div>' +
        '<div class="rank__bar"><span style="width:' + Math.max(3, (r.value / max) * 100).toFixed(1) + '%"></span></div></li>';
    }).join('') + '</ol>';
  }

  function entries(map, order) {
    var keys = order || Object.keys(map);
    return keys.filter(function (k) { return map[k] !== undefined; })
      .map(function (k) { return { name: label(k), value: map[k] }; });
  }

  function put(id, html) {
    var node = A.$(id);
    if (node) node.innerHTML = html;
  }

  function render(data) {
    var t = data.totals;
    [['flashcardSets', t.flashcardSets], ['flashcards', t.flashcards], ['tests', t.tests], ['questions', t.questions],
      ['attempts', t.attempts], ['groups', t.groups], ['groupMembers', t.groupMembers],
      ['studyHours', t.studyHours]].forEach(function (pair) {
      var node = document.querySelector('[data-ov="' + pair[0] + '"]');
      if (node) node.textContent = fmt(pair[1]);
    });

    var d = data.daily;
    put('chart-daily', lines(d.labels, [
      { name: 'Tài khoản mới', color: COLORS[0], values: d.newUsers },
      { name: 'Lượt làm đề', color: COLORS[1], values: d.testAttempts }
    ], { title: 'Hoạt động 14 ngày gần nhất' }));
    put('chart-minutes', lines(d.labels, [
      { name: 'Phút học', color: COLORS[2], values: d.studyMinutes }
    ], { title: 'Số phút học mỗi ngày' }));
    put('chart-activity', pie(entries(data.studyMinutesByActivity), { donut: true, centerLabel: 'phút', title: 'Thời gian học theo hoạt động' }));
    put('chart-tests-status', pie(entries(data.testsByStatus), { donut: true, centerLabel: 'đề', title: 'Đề theo trạng thái' }));
    put('chart-visibility', pie(entries(data.setsByVisibility), { title: 'Bộ flashcard theo hiển thị' }));
    put('chart-progress', pie(entries(data.cardProgress, ['MASTERED', 'REVIEW']), { donut: true, centerLabel: 'thẻ', title: 'Tiến độ học thẻ' }));
    put('chart-scores', bars(entries(data.scoreBuckets), { title: 'Phân bố điểm các lượt làm đề' }));
    put('chart-top-tests', ranking(data.topTests, 'lượt'));
    put('chart-top-groups', ranking(data.topGroups, 'thành viên'));
  }

  async function load() {
    try {
      render(await A.api('/overview'));
    } catch (error) {
      if (error.status === 401) return;
      ['chart-daily', 'chart-minutes', 'chart-activity', 'chart-tests-status', 'chart-visibility',
        'chart-progress', 'chart-scores', 'chart-top-tests', 'chart-top-groups'].forEach(function (id) {
        put(id, empty('Không tải được số liệu'));
      });
      A.toast(error.message, 'error');
    }
  }

  A.loadCharts = load;
  // Man Tong quan co the dang mo san khi script nay duoc nap
  if (A.state && A.state.token && A.state.view === 'dashboard') load();
})();
