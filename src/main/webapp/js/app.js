(function () {
    const prefersReducedMotion = window.matchMedia &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    // Smooth numeric count-up that preserves real server values if animation hasn't started
    document.querySelectorAll('[data-counter]').forEach(el => {
        const target = parseFloat(el.getAttribute('data-counter'));
        if (isNaN(target) || prefersReducedMotion || target === 0) return;

        const decimals = parseInt(el.getAttribute('data-decimals') || '0', 10);
        const duration = 700;
        const startTime = performance.now();

        function step(now) {
            const progress = Math.min(1, (now - startTime) / duration);
            const eased = 1 - Math.pow(1 - progress, 3);
            el.textContent = (target * eased).toFixed(decimals);
            if (progress < 1) {
                requestAnimationFrame(step);
            } else {
                el.textContent = target.toFixed(decimals);
            }
        }
        requestAnimationFrame(step);
    });

    // Dismissible notifications
    document.querySelectorAll('.alert').forEach(alertEl => {
        if (!alertEl.querySelector('.alert-dismiss')) {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'alert-dismiss';
            btn.setAttribute('aria-label', 'Dismiss notification');
            btn.textContent = '×';
            btn.addEventListener('click', () => {
                alertEl.style.opacity = '0';
                setTimeout(() => alertEl.remove(), 180);
            });
            alertEl.appendChild(btn);
        }
    });

    // Submit button loading feedback without breaking inline confirm dialogs
    document.querySelectorAll('form').forEach(form => {
        if (form.id === 'chat-send-form') return;
        form.addEventListener('submit', (e) => {
            if (e.defaultPrevented) return;
            const btn = form.querySelector('button[type="submit"]');
            if (btn && !btn.disabled) {
                btn.classList.add('is-loading');
            }
        });
    });

    // Render Canvas 2D booking status donut and INR revenue bar charts for Agent and Admin overviews
    function renderDashboardCharts(metaId, donutId, barId) {
        const chartMeta = document.getElementById(metaId);
        if (!chartMeta) return;

        const confirmed = parseInt(chartMeta.getAttribute('data-confirmed'), 10) || 0;
        const pending = parseInt(chartMeta.getAttribute('data-pending'), 10) || 0;
        const cancelled = parseInt(chartMeta.getAttribute('data-cancelled'), 10) || 0;

        const donut = document.getElementById(donutId);
        if (donut && donut.getContext) {
            const ctx = donut.getContext('2d');
            const cx = donut.width / 2;
            const cy = donut.height / 2;
            const radius = 82;
            const total = confirmed + pending + cancelled;
            const segments = [
                { val: confirmed, color: '#14B8A6' },
                { val: pending, color: '#F5B942' },
                { val: cancelled, color: '#ef4444' }
            ];

            if (total === 0) {
                ctx.beginPath();
                ctx.arc(cx, cy, radius, 0, Math.PI * 2);
                ctx.strokeStyle = '#e2e8f0';
                ctx.lineWidth = 26;
                ctx.stroke();
            } else {
                let startAngle = -Math.PI / 2;
                segments.forEach(seg => {
                    if (seg.val <= 0) return;
                    const slice = (seg.val / total) * Math.PI * 2;
                    ctx.beginPath();
                    ctx.arc(cx, cy, radius, startAngle, startAngle + slice);
                    ctx.strokeStyle = seg.color;
                    ctx.lineWidth = 28;
                    ctx.stroke();
                    startAngle += slice;
                });
            }

            ctx.fillStyle = '#071525';
            ctx.font = 'bold 20px system-ui, sans-serif';
            ctx.textAlign = 'center';
            ctx.textBaseline = 'middle';
            ctx.fillText(String(total), cx, cy - 8);
            ctx.fillStyle = '#64748b';
            ctx.font = '12px system-ui, sans-serif';
            ctx.fillText('Total Bookings', cx, cy + 12);
        }

        const bar = document.getElementById(barId);
        if (bar && bar.getContext) {
            const ctx = bar.getContext('2d');
            const values = [
                { label: 'Hotels', val: parseFloat(chartMeta.getAttribute('data-hotel-rev')) || 0, color: '#14B8A6' },
                { label: 'Flights', val: parseFloat(chartMeta.getAttribute('data-flight-rev')) || 0, color: '#F5B942' },
                { label: 'Cars', val: parseFloat(chartMeta.getAttribute('data-car-rev')) || 0, color: '#071525' }
            ];
            const maxVal = Math.max(100, ...values.map(v => v.val));
            const chartBottom = 170;
            const chartTop = 26;
            const chartHeight = chartBottom - chartTop;
            const barWidth = 58;
            const gap = 46;
            const startX = 52;

            ctx.strokeStyle = '#e2e8f0';
            ctx.beginPath();
            ctx.moveTo(25, chartBottom);
            ctx.lineTo(355, chartBottom);
            ctx.stroke();

            values.forEach((item, idx) => {
                const h = Math.max(4, (item.val / maxVal) * chartHeight);
                const x = startX + idx * (barWidth + gap);
                const y = chartBottom - h;

                ctx.fillStyle = item.color;
                ctx.beginPath();
                if (ctx.roundRect) {
                    ctx.roundRect(x, y, barWidth, h, [6, 6, 0, 0]);
                    ctx.fill();
                } else {
                    ctx.fillRect(x, y, barWidth, h);
                }

                ctx.fillStyle = '#071525';
                ctx.font = 'bold 11px system-ui, sans-serif';
                ctx.textAlign = 'center';
                ctx.fillText('₹' + Math.round(item.val), x + barWidth / 2, y - 8);

                ctx.fillStyle = '#475569';
                ctx.font = '12px system-ui, sans-serif';
                ctx.fillText(item.label, x + barWidth / 2, chartBottom + 18);
            });
        }
    }

    renderDashboardCharts('agent-charts-data', 'statusDonutChart', 'revenueBarChart');
    renderDashboardCharts('admin-charts-data', 'adminBookingDonut', 'adminRevenueBar');
})();
