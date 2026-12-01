// Small progressive enhancements; every page also works without JavaScript.
document.addEventListener('DOMContentLoaded', () => {

  // Filter table rows as you type.
  document.querySelectorAll('input[data-filter]').forEach(input => {
    const table = document.getElementById(input.dataset.filter);
    if (!table) return;
    const counter = document.querySelector('[data-count-for="' + input.dataset.filter + '"]');
    const rows = Array.from(table.tBodies[0].rows).filter(r => !r.classList.contains('empty-row'));
    input.addEventListener('input', () => {
      const q = input.value.trim().toLowerCase();
      let shown = 0;
      rows.forEach(r => {
        const match = !q || r.textContent.toLowerCase().includes(q);
        r.hidden = !match;
        if (match) shown++;
      });
      if (counter) counter.textContent = shown;
    });
  });

  // Filter a list of links (e.g. the SOP library) as you type.
  document.querySelectorAll('input[data-filter-list]').forEach(input => {
    const box = document.getElementById(input.dataset.filterList);
    if (!box) return;
    input.addEventListener('input', () => {
      const q = input.value.trim().toLowerCase();
      box.querySelectorAll('.sop-group').forEach(group => {
        let shown = 0;
        group.querySelectorAll('.sop-item').forEach(item => {
          const match = !q || item.textContent.toLowerCase().includes(q);
          item.hidden = !match;
          if (match) shown++;
        });
        group.hidden = shown === 0;
      });
    });
  });

  // Highlight the document open in the viewer and keep it in the address bar for sharing.
  document.querySelectorAll('a.sop-item[data-doc]').forEach(link => {
    link.addEventListener('click', () => {
      document.querySelectorAll('a.sop-item.active').forEach(a => a.classList.remove('active'));
      link.classList.add('active');
      const url = new URL(window.location.href);
      url.searchParams.set('doc', link.dataset.doc);
      window.history.replaceState(null, '', url);
    });
  });

    // Ask before destructive actions.
  document.querySelectorAll('form[data-confirm]').forEach(form => {
    form.addEventListener('submit', e => {
      if (!window.confirm(form.dataset.confirm)) e.preventDefault();
    });
  });

  // Submit filter forms when a select changes.
  document.querySelectorAll('select[data-autosubmit]').forEach(sel => {
    sel.addEventListener('change', () => {
      // Changing the cycle resets the department choice.
      if (sel.name === 'cycle') {
        const dept = sel.form.querySelector('select[name=department]');
        if (dept) dept.value = '';
      }
      sel.form.submit();
    });
  });

  // Report bars: width set from data-pct (CSP forbids inline styles).
  document.querySelectorAll('.bar[data-pct]').forEach(bar => {
    const pct = Math.max(0, Math.min(100, parseInt(bar.dataset.pct, 10) || 0));
    // Bars with data-full fill their whole track; others leave room for the value label.
    bar.style.width = (bar.hasAttribute('data-full') ? pct : pct * 0.7) + '%';
  });

  // Add a blank row to a repeating table (job request instruments).
  document.querySelectorAll('[data-add-row]').forEach(btn => {
    btn.addEventListener('click', () => {
      const tbody = document.getElementById(btn.dataset.addRow).tBodies[0];
      const last = tbody.rows[tbody.rows.length - 1];
      const index = tbody.rows.length;
      const row = last.cloneNode(true);
      row.querySelectorAll('input, select').forEach(el => {
        ['name', 'id'].forEach(attr => {
          const v = el.getAttribute(attr);
          if (v) el.setAttribute(attr, v.replace(/\[\d+\]/, '[' + index + ']').replace(/items\d+/, 'items' + index));
        });
        if (el.tagName === 'SELECT') el.selectedIndex = 0; else el.value = '';
      });
      tbody.appendChild(row);
      row.querySelector('input').focus();
    });
  });
});
