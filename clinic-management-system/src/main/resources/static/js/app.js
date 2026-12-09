document.addEventListener('DOMContentLoaded', () => {
    // 1. Mobile Sidebar Drawer Toggle
    const sidebar = document.querySelector('.sidebar');
    const menuBtn = document.querySelector('[data-sidebar-toggle]');
    let backdrop = document.querySelector('.sidebar-backdrop');

    if (sidebar && !backdrop) {
        backdrop = document.createElement('div');
        backdrop.className = 'sidebar-backdrop';
        document.body.appendChild(backdrop);
    }

    const closeSidebar = () => {
        if (!sidebar) return;
        sidebar.classList.remove('open');
        if (backdrop) backdrop.classList.remove('open');
    };

    if (menuBtn && sidebar) {
        menuBtn.addEventListener('click', () => {
            const isOpen = sidebar.classList.toggle('open');
            if (backdrop) backdrop.classList.toggle('open', isOpen);
        });
    }

    if (backdrop) {
        backdrop.addEventListener('click', closeSidebar);
    }

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closeSidebar();
    });

    // 2. Highlight Active Sidebar Link Automatically by Current URL
    const currentPath = window.location.pathname;
    document.querySelectorAll('.sidebar-link').forEach((link) => {
        const href = link.getAttribute('href');
        if (href && (currentPath === href || (href !== '/' && currentPath.startsWith(href)))) {
            link.classList.add('active');
            link.setAttribute('aria-current', 'page');
        }
    });

    // 3. Auto-dismiss Flash Success Alerts after 5 seconds
    document.querySelectorAll('.alert-success[data-auto-dismiss]').forEach((alertEl) => {
        setTimeout(() => {
            alertEl.style.transition = 'opacity 300ms ease';
            alertEl.style.opacity = '0';
            setTimeout(() => alertEl.remove(), 300);
        }, 5000);
    });
});