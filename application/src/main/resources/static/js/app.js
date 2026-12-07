/* SalesFlow front-end behaviour. No inline scripts are used anywhere (strict CSP). */
(function () {
  'use strict';
  var PALETTE = ['#B76E79', '#34364A', '#E3B7BD', '#6F7088', '#8E4F59', '#C9CAD8', '#D98E99', '#171827'];
  var fmtNum = function (v) { return Number(v).toLocaleString('en-IN', { maximumFractionDigits: 2 }); };

  /* ---- confirmation dialogs: <form data-confirm="..."> or <button data-confirm="..."> */
  document.addEventListener('submit', function (e) {
    var msg = e.target.getAttribute && e.target.getAttribute('data-confirm');
    if (msg && !window.confirm(msg)) e.preventDefault();
  });
  document.addEventListener('click', function (e) {
    var el = e.target.closest('[data-confirm]');
    if (el && el.tagName !== 'FORM' && !window.confirm(el.getAttribute('data-confirm'))) { e.preventDefault(); e.stopPropagation(); }
    var back = e.target.closest('[data-back]');
    if (back && document.referrer && document.referrer.indexOf(location.origin) === 0 && document.referrer.indexOf(back.getAttribute('href')) !== -1) {
      e.preventDefault(); history.back();
    }
    var tog = e.target.closest('#sf-toggle');
    if (tog) document.getElementById('sf-sidebar').classList.toggle('open');
  });

  /* ---- charts: <canvas data-chart='{"type":"bar","labels":[],"datasets":[{"label":"","data":[]}]}'> */
  function initCharts() {
    if (!window.Chart) return;
    document.querySelectorAll('canvas[data-chart]').forEach(function (cv) {
      var spec;
      try { spec = JSON.parse(cv.getAttribute('data-chart')); } catch (err) { return; }
      var round = spec.type === 'doughnut' || spec.type === 'pie';
      var datasets = spec.datasets.map(function (d, i) {
        var ds = { label: d.label, data: d.data };
        if (round) { ds.backgroundColor = spec.labels.map(function (_, j) { return PALETTE[j % PALETTE.length]; }); ds.borderColor = '#fff'; ds.borderWidth = 2; }
        else if (spec.type === 'line') { ds.borderColor = PALETTE[i]; ds.backgroundColor = PALETTE[i] + '33'; ds.fill = true; ds.tension = .3; ds.pointRadius = 3; }
        else { ds.backgroundColor = PALETTE[i]; ds.borderRadius = 5; }
        return ds;
      });
      var opts = { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: round || datasets.length > 1, position: 'bottom' },
        tooltip: { callbacks: { label: function (c) { return (c.dataset.label ? c.dataset.label + ': ' : '') + fmtNum(c.parsed.y !== undefined && c.parsed.y !== null ? c.parsed.y : c.parsed); } } } } };
      if (!round) opts.scales = { y: { beginAtZero: true, ticks: { callback: function (v) { return fmtNum(v); } }, grid: { color: '#F0E4E5' } }, x: { grid: { display: false } } };
      cv.setAttribute('role', 'img');
      new Chart(cv, { type: spec.type, data: { labels: spec.labels, datasets: datasets }, options: opts });
    });
  }

  /* ---- toggles: <input type=checkbox data-toggle="#target"> shows/hides target */
  function bindToggles() {
    document.querySelectorAll('[data-toggle]').forEach(function (cb) {
      var t = document.querySelector(cb.getAttribute('data-toggle'));
      if (!t) return;
      var apply = function () { t.classList.toggle('d-none', !cb.checked); };
      cb.addEventListener('change', apply); apply();
    });
    /* deal stage selector: show reason / final value fields depending on the chosen stage type */
    document.querySelectorAll('select[data-stage-select]').forEach(function (sel) {
      var form = sel.closest('form');
      var apply = function () {
        var type = sel.options[sel.selectedIndex].getAttribute('data-type');
        form.querySelectorAll('.stage-lost-only').forEach(function (e) { e.classList.toggle('d-none', type !== 'LOST'); });
        form.querySelectorAll('.stage-won-only').forEach(function (e) { e.classList.toggle('d-none', type !== 'WON'); });
      };
      sel.addEventListener('change', apply); apply();
    });
  }

  /* ---- calendar (month grid of tasks/follow-ups/meetings) */
  function initCalendar() {
    var root = document.getElementById('sf-calendar');
    if (!root) return;
    var cur = new Date(); cur.setDate(1);
    var title = document.getElementById('cal-title');
    var iso = function (d) { return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0'); };
    function render() {
      var first = new Date(cur.getFullYear(), cur.getMonth(), 1);
      var start = new Date(first); start.setDate(1 - ((first.getDay() + 6) % 7));   // Monday-first grid
      var end = new Date(start); end.setDate(start.getDate() + 41);
      title.textContent = first.toLocaleString('en-GB', { month: 'long', year: 'numeric' });
      fetch(root.getAttribute('data-url') + '?start=' + iso(start) + '&end=' + iso(end), { credentials: 'same-origin', headers: { 'Accept': 'application/json' } })
        .then(function (r) { if (!r.ok) throw new Error(r.status); return r.json(); })
        .then(function (events) {
          var byDay = {};
          events.forEach(function (ev) { var k = ev.start.substring(0, 10); (byDay[k] = byDay[k] || []).push(ev); });
          root.innerHTML = '';
          ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].forEach(function (n) { var h = document.createElement('div'); h.className = 'h'; h.textContent = n; root.appendChild(h); });
          var todayIso = iso(new Date());
          for (var i = 0; i < 42; i++) {
            var day = new Date(start); day.setDate(start.getDate() + i);
            var cell = document.createElement('div');
            cell.className = 'd' + (day.getMonth() !== first.getMonth() ? ' o' : '') + (iso(day) === todayIso ? ' today' : '');
            var n = document.createElement('span'); n.className = 'n'; n.textContent = day.getDate(); cell.appendChild(n);
            var list = byDay[iso(day)] || [];
            list.slice(0, 3).forEach(function (ev) { cell.appendChild(chip(ev)); });
            if (list.length > 3) {
              var more = document.createElement('a'); more.href = '#'; more.className = 'more'; more.textContent = '+' + (list.length - 3) + ' more';
              more.addEventListener('click', function (e) { e.preventDefault(); var c = e.target.parentNode; list.slice(3).forEach(function (ev) { c.insertBefore(chip(ev), e.target); }); e.target.remove(); });
              cell.appendChild(more);
            }
            root.appendChild(cell);
          }
        })
        .catch(function () { root.innerHTML = '<div class="alert alert-danger m-3">The calendar could not be loaded.</div>'; });
    }
    function chip(ev) {
      var a = document.createElement('a');
      var time = ev.start.substring(11, 16);
      a.className = 'e' + (ev.status === 'COMPLETED' ? ' done' : ev.overdue ? ' overdue' : '');
      a.href = ev.url; a.textContent = time + ' ' + ev.title; a.title = ev.type + ' - ' + ev.assignee + ' (' + ev.status + ')';
      return a;
    }
    document.getElementById('cal-prev').addEventListener('click', function () { cur.setMonth(cur.getMonth() - 1); render(); });
    document.getElementById('cal-next').addEventListener('click', function () { cur.setMonth(cur.getMonth() + 1); render(); });
    document.getElementById('cal-today').addEventListener('click', function () { cur = new Date(); cur.setDate(1); render(); });
    render();
  }

  /* ---- quotation line editor (the server recalculates every figure; this is a live preview only) */
  function initQuotation() {
    var body = document.getElementById('quote-lines');
    if (!body) return;
    var tpl = document.getElementById('line-template');
    var money = function (v) { return fmtNum(v.toFixed(2)); };

    function recalc() {
      var sub = 0, disc = 0, tax = 0;
      body.querySelectorAll('tr.line').forEach(function (tr) {
        var sel = tr.querySelector('select');
        var opt = sel.options[sel.selectedIndex];
        var rate = parseFloat(opt && opt.getAttribute('data-tax')) || 0;
        var q = parseFloat(tr.querySelector('.q-qty').value) || 0;
        var p = parseFloat(tr.querySelector('.q-price').value) || 0;
        var d = parseFloat(tr.querySelector('.q-disc').value) || 0;
        var gross = q * p, da = gross * d / 100, t = (gross - da) * rate / 100;
        sub += gross; disc += da; tax += t;
        tr.querySelector('.q-tax').textContent = rate + '%';
        tr.querySelector('.q-total').textContent = sel.value ? money(gross - da + t) : '-';
      });
      document.getElementById('t-sub').textContent = money(sub);
      document.getElementById('t-disc').textContent = '- ' + money(disc);
      document.getElementById('t-tax').textContent = money(tax);
      document.getElementById('t-grand').textContent = money(sub - disc + tax);
    }
    function reindex() {
      body.querySelectorAll('tr.line').forEach(function (tr, i) {
        tr.querySelectorAll('[data-field]').forEach(function (inp) { inp.name = 'lines[' + i + '].' + inp.getAttribute('data-field'); });
      });
    }
    function addRow() {
      var frag = tpl.content.cloneNode(true);
      body.appendChild(frag);
      reindex(); recalc();
    }
    body.addEventListener('change', function (e) {
      if (e.target.matches('select')) {
        var opt = e.target.options[e.target.selectedIndex];
        var price = e.target.closest('tr').querySelector('.q-price');
        if (opt && opt.getAttribute('data-price') && (!price.value || price.dataset.auto === '1')) { price.value = opt.getAttribute('data-price'); price.dataset.auto = '1'; }
      }
      recalc();
    });
    body.addEventListener('input', function (e) { if (e.target.classList.contains('q-price')) e.target.dataset.auto = '0'; recalc(); });
    body.addEventListener('click', function (e) {
      var rm = e.target.closest('.q-remove');
      if (rm) { if (body.querySelectorAll('tr.line').length > 1) { rm.closest('tr').remove(); reindex(); recalc(); } }
    });
    document.getElementById('add-line').addEventListener('click', addRow);
    body.closest('form').addEventListener('submit', reindex);

    /* only show deals that belong to the chosen customer */
    var cust = document.getElementById('q-customer'), deal = document.getElementById('q-deal');
    if (cust && deal) {
      var filterDeals = function () {
        Array.prototype.forEach.call(deal.options, function (o) {
          if (!o.value) return;
          var ok = o.getAttribute('data-customer') === cust.value;
          o.hidden = !ok; o.disabled = !ok;
          if (!ok && o.selected) deal.value = '';
        });
      };
      cust.addEventListener('change', filterDeals); filterDeals();
    }
    reindex(); recalc();
  }

  document.addEventListener('DOMContentLoaded', function () {
    initCharts(); bindToggles(); initCalendar(); initQuotation();
  });
})();
