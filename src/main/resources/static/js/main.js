/**
 * ═══════════════════════════════════════════════
 *  RUBIK'S SOLVER — CINEMATIC ANIMATION ENGINE
 *  Global JS loaded on every page.
 * ═══════════════════════════════════════════════
 */

(function () {
    'use strict';

    // ─── CURSOR ────────────────────────────────
    let cursorX = window.innerWidth / 2;
    let cursorY = window.innerHeight / 2;
    let outerX = cursorX;
    let outerY = cursorY;

    const cursorInner = document.querySelector('.cursor-inner');
    const cursorOuter = document.querySelector('.cursor-outer');

    // Skip cursor on touch devices
    const isTouchDevice = ('ontouchstart' in window) || (navigator.maxTouchPoints > 0);

    if (!isTouchDevice && cursorInner && cursorOuter) {
        window.addEventListener('mousemove', (e) => {
            cursorX = e.clientX;
            cursorY = e.clientY;
            cursorInner.style.left = cursorX + 'px';
            cursorInner.style.top = cursorY + 'px';
        });

        // Expand outer ring on hoverable elements
        const hoverTargets = 'a, button, .btn-primary, .btn-secondary, .nav-links a, .palette-swatch, .sticker-clickable, input, .card';
        document.addEventListener('mouseover', (e) => {
            if (e.target.closest(hoverTargets)) {
                cursorOuter.classList.add('hovering');
            }
        });
        document.addEventListener('mouseout', (e) => {
            if (e.target.closest(hoverTargets)) {
                cursorOuter.classList.remove('hovering');
            }
        });

        // Outer ring lerp loop
        function animateCursor() {
            outerX += (cursorX - outerX) * 0.15;
            outerY += (cursorY - outerY) * 0.15;
            cursorOuter.style.left = outerX + 'px';
            cursorOuter.style.top = outerY + 'px';
            requestAnimationFrame(animateCursor);
        }
        animateCursor();
    }


    // ─── GRID DOT DRIFT ───────────────────────
    const gridDots = document.querySelectorAll('.grid-dot');
    function updateGridDots() {
        const scrollTop = window.scrollY || window.pageYOffset || 0;
        const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
        const scroll = scrollTop / maxScroll;

        gridDots.forEach((dot, i) => {
            const startY = (i * 19) % 80 + 10;
            let speed = 80 + (i * 47) % 160;
            if (i % 2 === 0) speed = -speed;
            let y = startY + scroll * speed;
            y = ((y % 100) + 100) % 100;
            dot.style.top = y + '%';
        });
    }
    if (gridDots.length) {
        window.addEventListener('scroll', updateGridDots, { passive: true });
        updateGridDots();
    }


    // ─── PER-LETTER TITLE SPLIT ───────────────
    function splitTitlesIntoChars() {
        const titles = document.querySelectorAll('.anim-title');
        titles.forEach((title) => {
            if (title.dataset.split === 'done') return;
            const html = title.innerHTML;
            let newHTML = '';
            let counter = 0;
            const parts = html.split(/(<br\s*\/?>)/i);
            parts.forEach((part) => {
                if (part.toLowerCase().startsWith('<br')) {
                    newHTML += part;
                } else {
                    for (let i = 0; i < part.length; i++) {
                        if (part[i] === ' ') {
                            newHTML += ' ';
                        } else {
                            newHTML += '<span class="char" style="transition-delay:' + (counter * 0.035) + 's">' + part[i] + '</span>';
                            counter++;
                        }
                    }
                }
            });
            title.innerHTML = newHTML;
            title.dataset.split = 'done';
        });
    }


    // ─── INTERSECTION OBSERVER (REVEAL) ───────
    function setupRevealObserver() {
        const revealElements = document.querySelectorAll('.anim-title, .anim-section, .anim-card');
        if (!revealElements.length) return;

        const observer = new IntersectionObserver((entries) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('revealed');
                    observer.unobserve(entry.target);
                }
            });
        }, {
            threshold: 0.15,
            rootMargin: '0px 0px -40px 0px'
        });

        revealElements.forEach((el, i) => {
            // Stagger cards
            if (el.classList.contains('anim-card')) {
                el.style.transitionDelay = (i * 0.08) + 's';
            }
            observer.observe(el);
        });
    }


    // ─── PAGE ENTRANCE ────────────────────────
    function pageEntrance() {
        // Stagger the navbar in
        const navbar = document.querySelector('.navbar');
        if (navbar) {
            navbar.style.opacity = '0';
            navbar.style.transform = 'translateY(-10px)';
            navbar.style.transition = 'opacity 0.6s cubic-bezier(0.16, 1, 0.3, 1), transform 0.6s cubic-bezier(0.16, 1, 0.3, 1)';
            requestAnimationFrame(() => {
                requestAnimationFrame(() => {
                    navbar.style.opacity = '1';
                    navbar.style.transform = 'translateY(0)';
                });
            });
        }

        // Animate grid lines in
        const gridLines = document.querySelector('.grid-lines');
        const gridHLine = document.querySelector('.grid-horizontal-line');
        [gridLines, gridHLine].forEach((el) => {
            if (!el) return;
            el.style.opacity = '0';
            el.style.transition = 'opacity 1.5s ease';
            setTimeout(() => { el.style.opacity = '1'; }, 300);
        });
    }


    // ─── INIT ─────────────────────────────────
    document.addEventListener('DOMContentLoaded', () => {
        splitTitlesIntoChars();
        setupRevealObserver();
        pageEntrance();
    });

})();
