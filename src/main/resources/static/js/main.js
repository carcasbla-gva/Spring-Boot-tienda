(function () {
    'use strict';

    // Marca que JS está activo (habilita animaciones de aparición)
    document.documentElement.classList.add('js');

    function init() {
        var header = document.getElementById('siteHeader');
        var navToggle = document.getElementById('navToggle');

        // --- Menú móvil ---
        if (header && navToggle) {
            navToggle.addEventListener('click', function () {
                var open = header.classList.toggle('nav-open');
                document.body.classList.toggle('nav-locked', open);
                navToggle.setAttribute('aria-expanded', open ? 'true' : 'false');
                navToggle.innerHTML = open
                    ? '<i class="bi bi-x-lg"></i>'
                    : '<i class="bi bi-list"></i>';
            });

            header.querySelectorAll('.main-nav a').forEach(function (link) {
                link.addEventListener('click', function () {
                    if (window.innerWidth < 1100) {
                        header.classList.remove('nav-open');
                        document.body.classList.remove('nav-locked');
                        navToggle.setAttribute('aria-expanded', 'false');
                        navToggle.innerHTML = '<i class="bi bi-list"></i>';
                    }
                });
            });

            // Dropdown en móvil
            header.querySelectorAll('.nav-dropdown-toggle').forEach(function (toggle) {
                toggle.addEventListener('click', function () {
                    if (window.innerWidth < 1100) {
                        var parent = toggle.closest('.nav-dropdown');
                        var open = parent.classList.toggle('is-open');
                        toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
                    }
                });
            });
        }

        // --- Botón volver arriba ---
        var backTop = document.querySelector('.back-to-top');
        if (backTop) {
            function updateBackTop() {
                backTop.style.display = window.scrollY > 300 ? 'flex' : 'none';
            }
            window.addEventListener('scroll', updateBackTop, { passive: true });
            updateBackTop();

            backTop.addEventListener('click', function () {
                window.scrollTo({ top: 0, behavior: 'smooth' });
            });
        }

        // --- Reveal on scroll ---
        var reveals = document.querySelectorAll('.reveal');
        if ('IntersectionObserver' in window && reveals.length) {
            var observer = new IntersectionObserver(function (entries) {
                entries.forEach(function (entry) {
                    if (entry.isIntersecting) {
                        entry.target.classList.add('is-visible');
                        observer.unobserve(entry.target);
                    }
                });
            }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' });

            reveals.forEach(function (el) { observer.observe(el); });
        } else {
            reveals.forEach(function (el) { el.classList.add('is-visible'); });
        }
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }

    // --- Modal de vídeo ---
    var videoSrc = null;
    document.addEventListener('click', function (event) {
        var trigger = event.target.closest('.btn-play');
        if (trigger) {
            videoSrc = trigger.getAttribute('data-src');
        }
    });

    document.addEventListener('shown.bs.modal', function (event) {
        if (event.target && event.target.id === 'videoModal') {
            var frame = document.getElementById('video');
            if (frame && videoSrc) {
                frame.setAttribute('src', videoSrc + '?autoplay=1&modestbranding=1&showinfo=0');
            }
        }
    });

    document.addEventListener('hidden.bs.modal', function (event) {
        if (event.target && event.target.id === 'videoModal') {
            var frame = document.getElementById('video');
            if (frame) {
                frame.setAttribute('src', '');
            }
        }
    });
})();
