document.addEventListener('DOMContentLoaded', function () {
    // 1. Password visibility toggles
    document.querySelectorAll('[data-pw-toggle]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            var input = document.getElementById(btn.getAttribute('data-pw-toggle'));
            if (!input) return;
            var show = input.type === 'password';
            input.type = show ? 'text' : 'password';
            btn.setAttribute('aria-label', show ? 'Şifreyi gizle' : 'Şifreyi göster');
            btn.classList.toggle('text-primary', show);
        });
    });

    // 2. Live password rules feedback (mirrors SifreKurallari)
    document.querySelectorAll('[data-pw-check]').forEach(function (input) {
        var box = document.getElementById(input.getAttribute('data-pw-check'));
        if (!box) return;
        var update = function () {
            var v = input.value || '';
            var checks = {
                len: v.length >= 8,
                upper: /[A-ZÇĞİÖŞÜ]/.test(v),
                digit: /[0-9]/.test(v),
                special: /[^A-Za-z0-9ÇĞİÖŞÜçğıöşü\s]/.test(v)
            };
            Object.keys(checks).forEach(function (k) {
                var el = box.querySelector('[data-rule="' + k + '"]');
                if (el) el.classList.toggle('ok', checks[k]);
            });
        };
        input.addEventListener('input', update);
        update();
    });

    // 3. Live textarea character counter
    document.querySelectorAll('[data-char-count]').forEach(function (ta) {
        var out = document.getElementById(ta.getAttribute('data-char-count'));
        if (!out) return;
        var max = ta.getAttribute('maxlength') || '';
        var render = function () {
            out.textContent = ta.value.length + (max ? ' / ' + max : '');
        };
        ta.addEventListener('input', render);
        render();
    });

    // 4. Quick client-side table filter
    document.querySelectorAll('[data-table-filter]').forEach(function (input) {
        var table = document.getElementById(input.getAttribute('data-table-filter'));
        if (!table) return;
        input.addEventListener('input', function () {
            var q = input.value.trim().toLocaleLowerCase('tr');
            var rows = table.querySelectorAll('tbody tr[data-filter-row]');
            var visible = 0;
            rows.forEach(function (row) {
                var match = !q || row.textContent.toLocaleLowerCase('tr').indexOf(q) !== -1;
                row.style.display = match ? '' : 'none';
                if (match) visible++;
            });
            var emptyEl = document.getElementById(input.getAttribute('data-empty-target'));
            if (emptyEl) emptyEl.classList.toggle('d-none', visible > 0 || rows.length === 0);
        });
    });

    // 5. Confirmation forms (graceful enhancement over native confirm)
    document.querySelectorAll('form[data-confirm]').forEach(function (form) {
        form.addEventListener('submit', function (e) {
            var msg = form.getAttribute('data-confirm');
            if (msg && !window.confirm(msg)) {
                e.preventDefault();
            }
        });
    });

    // 5b. Çift tıklama aynı formu iki kez göndermesin (data-confirm'de vazgeçilen gönderim sayılmaz)
    document.addEventListener('submit', function (e) {
        if (e.defaultPrevented || e.target.method !== 'post') return;
        if (e.target.dataset.gonderildi) e.preventDefault();
        e.target.dataset.gonderildi = 'true';
    });
    // Geri tuşuyla önbellekten dönen sayfada form yeniden gönderilebilsin
    window.addEventListener('pageshow', function (e) {
        if (!e.persisted) return;
        document.querySelectorAll('form[data-gonderildi]').forEach(function (f) { delete f.dataset.gonderildi; });
    });

    // 6. Auto-submit select/date helpers when marked
    document.querySelectorAll('[data-auto-submit]').forEach(function (el) {
        el.addEventListener('change', function () {
            if (el.form) el.form.submit();
        });
    });

    // 7. Ensure Bootstrap modals always live directly under <body> so no stacking context can trap them
    document.querySelectorAll('.modal').forEach(function (modalEl) {
        if (modalEl.parentElement !== document.body) {
            document.body.appendChild(modalEl);
        }
    });

    // 8. Dynamic modal action & field prefill (brans, poliklinik, randevu iptali)
    document.querySelectorAll('[data-modal-action]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            var modalSel = btn.getAttribute('data-bs-target');
            var modal = modalSel ? document.querySelector(modalSel) : null;
            if (!modal) return;
            var form = modal.querySelector('form');
            if (form) {
                form.reset(); // başka satır için yazılıp vazgeçilen metin kalmasın
                form.setAttribute('action', btn.getAttribute('data-modal-action'));
            }
            var titleEl = modal.querySelector('[data-modal-title]');
            if (titleEl && btn.dataset.modalTitle) titleEl.textContent = btn.dataset.modalTitle;
            var descEl = modal.querySelector('[data-modal-desc]');
            if (descEl && btn.dataset.modalDesc) descEl.textContent = btn.dataset.modalDesc;
            modal.querySelectorAll('[data-fill]').forEach(function (field) {
                var key = field.getAttribute('data-fill');
                if (btn.dataset[key] !== undefined) {
                    field.value = btn.dataset[key];
                }
            });
        });
    });
});
