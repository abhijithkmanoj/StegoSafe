/* ============================================================
   StegoSafe — UI interactions
   Theme toggle, dropzones, validation, toasts, copy, spinners
   ============================================================ */
(function () {
    'use strict';

    const MAX_FILE_MB = 5;
    const MAX_FILE_BYTES = MAX_FILE_MB * 1024 * 1024;

    // Only hide .reveal content when JS is active (avoids invisible page if JS fails)
    document.documentElement.classList.add('js');

    /* ---------- Theme ---------- */
    const html = document.documentElement;
    const themeBtn = document.getElementById('themeToggle');
    const SUN = '☀️';
    const MOON = '🌙';

    function applyTheme(theme) {
        html.setAttribute('data-theme', theme);
        if (themeBtn) themeBtn.textContent = theme === 'dark' ? SUN : MOON;
        try { localStorage.setItem('stegosafe-theme', theme); } catch (e) { /* ignore */ }
    }

    // Respect saved preference, else default to dark
    let saved = 'dark';
    try { saved = localStorage.getItem('stegosafe-theme') || 'dark'; } catch (e) { /* ignore */ }
    applyTheme(saved);

    if (themeBtn) {
        themeBtn.setAttribute('aria-label', 'Toggle dark / light theme');
        themeBtn.addEventListener('click', () => {
            const next = html.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
            applyTheme(next);
        });
    }

    /* ---------- Toast ---------- */
    let toastTimer;
    const toastEl = document.getElementById('toast');
    function showToast(message, type) {
        if (!toastEl) return;
        toastEl.textContent = message;
        toastEl.className = 'toast' + (type ? ' ' + type : '');
        // force reflow so the transition replays
        void toastEl.offsetWidth;
        toastEl.classList.add('show');
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => toastEl.classList.remove('show'), 3200);
    }

    /* ---------- Helpers ---------- */
    function formatSize(bytes) {
        if (bytes >= 1024 * 1024) return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
        if (bytes >= 1024) return (bytes / 1024).toFixed(1) + ' KB';
        return bytes + ' B';
    }

    function validatePng(file) {
        if (!file) return 'Please choose a PNG image.';
        if (file.type && file.type !== 'image/png' && !file.name.toLowerCase().endsWith('.png')) {
            return 'Only PNG images are supported.';
        }
        if (file.size > MAX_FILE_BYTES) {
            return 'Image exceeds the ' + MAX_FILE_MB + ' MB limit.';
        }
        return null;
    }

    /* ---------- Dropzone ---------- */
    function initDropzone(form, opts) {
        const dz = document.getElementById(opts.dzId);
        const input = document.getElementById(opts.inputId);
        const meta = document.getElementById(opts.metaId);
        if (!dz || !input || !form) return;

        const dzIcon = dz.querySelector('.dz-icon');
        const dzText = dz.querySelector('.dz-text');
        const dzHint = dz.querySelector('.dz-hint');
        const preview = document.createElement('img');
        preview.className = 'dz-preview';
        preview.alt = 'Selected image preview';

        function reset() {
            dz.classList.remove('has-file');
            meta.innerHTML = '';
            meta.classList.remove('has-file');
            if (preview.parentNode) preview.remove();
            if (dzIcon) dzIcon.style.display = '';
            if (dzText) dzText.style.display = '';
            if (dzHint) dzHint.style.display = '';
        }

        function render(file) {
            const error = validatePng(file);
            if (error) {
                showToast(error, 'error');
                input.value = '';
                reset();
                return;
            }
            dz.classList.add('has-file');
            if (dzIcon) dzIcon.style.display = 'none';
            if (dzText) dzText.style.display = 'none';
            if (dzHint) dzHint.style.display = 'none';

            // Image preview
            try {
                preview.src = URL.createObjectURL(file);
                dz.appendChild(preview);
            } catch (e) { /* not critical */ }

            meta.innerHTML = '<span class="ok">✔</span> ' +
                '<span>' + escapeHtml(file.name) + '</span> &middot; ' + formatSize(file.size);
            meta.classList.add('has-file');
        }

        function handleFile(file) {
            if (file) render(file);
        }

        // File input change
        input.addEventListener('change', function () {
            handleFile(input.files[0]);
        });

        // Drag & drop
        ['dragenter', 'dragover'].forEach(function (evt) {
            dz.addEventListener(evt, function (e) {
                e.preventDefault();
                dz.classList.add('dragover');
            });
        });
        ['dragleave', 'drop'].forEach(function (evt) {
            dz.addEventListener(evt, function (e) {
                e.preventDefault();
                dz.classList.remove('dragover');
            });
        });
        dz.addEventListener('drop', function (e) {
            const file = e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0];
            if (file) {
                // Sync the dropped file back onto the hidden input so it submits
                try {
                    const dt = new DataTransfer();
                    dt.items.add(file);
                    input.files = dt.files;
                } catch (err) { /* older browsers: fall through */ }
                handleFile(file);
            }
        });

        // Whole dropzone click opens picker (unless the click lands on the input itself)
        dz.addEventListener('click', function (e) {
            if (e.target !== input) input.click();
        });

        // If a file is chosen then the form resets (e.g., after encode download)
        form.addEventListener('reset', reset);
    }

    function escapeHtml(str) {
        const div = document.createElement('div');
        div.textContent = str;
        return div.innerHTML;
    }

    /* ---------- Character counter ---------- */
    function initCharCounter() {
        const msg = document.getElementById('secretMessage');
        const counter = document.getElementById('charCount');
        if (!msg || !counter) return;
        const max = msg.getAttribute('maxlength') || '1000';

        function update() {
            counter.textContent = msg.value.length + ' / ' + max;
            counter.classList.toggle('limit', msg.value.length > parseInt(max, 10) * 0.9);
        }

        msg.addEventListener('input', update);

        // Keep the counter in sync when the form is reset (e.g. after encode download)
        if (msg.form) {
            msg.form.addEventListener('reset', function () {
                counter.textContent = '0 / ' + max;
                counter.classList.remove('limit');
            });
        }

        update();
    }

    /* ---------- Submit spinners ---------- */
    function initSubmitSpinner() {
        document.querySelectorAll('form[data-spinner]').forEach(function (form) {
            const btn = form.querySelector('button[type="submit"]');
            if (!btn) return;
            form.addEventListener('submit', function () {
                btn.classList.add('loading');
                btn.disabled = true;

                // Encode returns a file download (page never navigates), so
                // revert the spinner after the download starts and reset the form.
                if (form.dataset.download) {
                    setTimeout(function () {
                        btn.classList.remove('loading');
                        btn.disabled = false;
                        showToast('Secret embedded — your download has started!', 'success');
                        form.reset();
                    }, 1500);
                }
            });
        });
    }

    /* ---------- Copy decoded message ---------- */
    function initCopyButton() {
        const copyBtn = document.getElementById('copySecret');
        const textEl = document.getElementById('decodedSecret');
        if (!copyBtn || !textEl) return;

        copyBtn.addEventListener('click', function () {
            const text = textEl.textContent.trim();
            function copied() {
                copyBtn.textContent = '✓ Copied';
                copyBtn.classList.add('copied');
                showToast('Secret copied to clipboard', 'success');
                setTimeout(function () {
                    copyBtn.textContent = '📋 Copy';
                    copyBtn.classList.remove('copied');
                }, 1800);
            }
            if (navigator.clipboard && navigator.clipboard.writeText) {
                navigator.clipboard.writeText(text).then(copied).catch(function () { fallbackCopy(text, copied); });
            } else {
                fallbackCopy(text, copied);
            }
        });
    }

    function fallbackCopy(text, onDone) {
        const ta = document.createElement('textarea');
        ta.value = text;
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        try { document.execCommand('copy'); onDone(); } catch (e) { /* ignore */ }
        document.body.removeChild(ta);
    }

    /* ---------- Scroll reveal ---------- */
    function initReveal() {
        const els = document.querySelectorAll('.reveal');
        if (!('IntersectionObserver' in window)) {
            els.forEach(function (el) { el.classList.add('in-view'); });
            return;
        }
        const io = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (entry.isIntersecting) {
                    entry.target.classList.add('in-view');
                    io.unobserve(entry.target);
                }
            });
        }, { threshold: 0.12 });
        els.forEach(function (el) { io.observe(el); });
    }

    /* ---------- Boot ---------- */
    initCharCounter();
    initSubmitSpinner();
    initCopyButton();
    initReveal();

    initDropzone(document.getElementById('encodeForm'), {
        dzId: 'encodeDropzone', inputId: 'encodeFile', metaId: 'encodeMeta'
    });
    initDropzone(document.getElementById('decodeForm'), {
        dzId: 'decodeDropzone', inputId: 'decodeFile', metaId: 'decodeMeta'
    });

    // Smooth-scroll to decoded result if present
    if (document.getElementById('decodedSecret')) {
        setTimeout(function () {
            const el = document.getElementById('decodedSecret');
            el.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }, 250);
    }
})();
