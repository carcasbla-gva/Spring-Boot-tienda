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

        // --- Barra de progreso de scroll ---
        var scrollBar = document.querySelector('.scroll-progress');
        if (!scrollBar) {
            scrollBar = document.createElement('div');
            scrollBar.className = 'scroll-progress';
            scrollBar.setAttribute('aria-hidden', 'true');
            document.body.appendChild(scrollBar);
        }

        function updateScrollProgress() {
            var docHeight = document.documentElement.scrollHeight - window.innerHeight;
            var ratio = docHeight > 0 ? Math.min(Math.max(window.scrollY / docHeight, 0), 1) : 0;
            scrollBar.style.transform = 'scaleX(' + ratio + ')';
        }
        window.addEventListener('scroll', updateScrollProgress, { passive: true });
        window.addEventListener('resize', updateScrollProgress, { passive: true });
        updateScrollProgress();

        // --- Botón volver arriba con animación ---
        var backTop = document.querySelector('.back-to-top');
        if (backTop) {
            function updateBackTop() {
                backTop.classList.toggle('is-visible', window.scrollY > 300);
            }
            window.addEventListener('scroll', updateBackTop, { passive: true });
            updateBackTop();

            function smoothScrollToTop(duration) {
                var startY = window.scrollY || window.pageYOffset;
                if (startY <= 0) return;
                if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
                    window.scrollTo(0, 0);
                    return;
                }
                var startTime = null;
                function step(timestamp) {
                    if (!startTime) startTime = timestamp;
                    var elapsed = timestamp - startTime;
                    var progress = Math.min(elapsed / duration, 1);
                    var eased = progress < 0.5
                        ? 4 * progress * progress * progress
                        : 1 - Math.pow(-2 * progress + 2, 3) / 2;
                    window.scrollTo(0, Math.round(startY * (1 - eased)));
                    if (progress < 1) {
                        window.requestAnimationFrame(step);
                    }
                }
                window.requestAnimationFrame(step);
            }

            backTop.addEventListener('click', function () {
                backTop.classList.remove('is-launching');
                void backTop.offsetWidth;
                backTop.classList.add('is-launching');
                smoothScrollToTop(650);
                window.setTimeout(function () {
                    backTop.classList.remove('is-launching');
                }, 600);
            });
        }

        // --- Reveal on scroll (con cascada en rejillas) ---
        function initReveals() {
            var gridCards = document.querySelectorAll('.product-grid > *, .service-grid > *, .team-grid > *, .blog-grid > *');
            gridCards.forEach(function (card, idx) {
                card.classList.add('reveal');
                card.style.setProperty('--reveal-delay', ((idx % 6) * 65) + 'ms');
            });

            var reveals = document.querySelectorAll('.reveal');
            if ('IntersectionObserver' in window && reveals.length) {
                var observer = new IntersectionObserver(function (entries) {
                    entries.forEach(function (entry) {
                        if (entry.isIntersecting) {
                            entry.target.classList.add('is-visible');
                            observer.unobserve(entry.target);
                        }
                    });
                }, { threshold: 0.08, rootMargin: '0px 0px -30px 0px' });

                reveals.forEach(function (el) { observer.observe(el); });
            } else {
                reveals.forEach(function (el) { el.classList.add('is-visible'); });
            }
        }
        initReveals();

        // --- Transición fluida entre páginas del mismo sitio ---
        var isNavigating = false;

        function updateActiveNav(targetUrl) {
            var path = targetUrl.pathname;
            document.querySelectorAll('.main-nav a.nav-link').forEach(function (a) {
                try {
                    var linkPath = new URL(a.href, window.location.origin).pathname;
                    var isCart = path === '/cart' || path === '/cart/';
                    var linkIsCart = linkPath === '/cart' || linkPath === '/cart/';
                    a.classList.toggle('active', isCart ? linkIsCart : linkPath === path);
                } catch (e) { /* ignore */ }
            });
        }

        function navigateFluidly(targetHref, pushHistory) {
            if (isNavigating) return;
            isNavigating = true;
            document.body.classList.add('is-leaving');

            var fetchPromise = fetch(targetHref, {
                headers: { 'X-Requested-With': 'fluid-nav' }
            }).then(function (response) {
                if (!response.ok || response.redirected) {
                    throw new Error('Fallback to full navigation');
                }
                return response.text();
            });

            var delayPromise = new Promise(function (resolve) {
                window.setTimeout(resolve, 180);
            });

            Promise.all([fetchPromise, delayPromise])
                .then(function (results) {
                    var html = results[0];
                    var doc = new DOMParser().parseFromString(html, 'text/html');
                    var newMain = doc.querySelector('main');
                    var hasHeader = doc.querySelector('.site-header');
                    var currentMain = document.querySelector('main');

                    if (!newMain || !hasHeader || !currentMain) {
                        window.location.href = targetHref;
                        return;
                    }

                    document.title = doc.title;
                    currentMain.replaceWith(newMain);

                    var newBadge = doc.getElementById('cart-total-badge');
                    var currentBadge = document.getElementById('cart-total-badge');
                    if (newBadge && currentBadge) {
                        currentBadge.textContent = newBadge.textContent;
                    }

                    var parsedUrl = new URL(targetHref, window.location.origin);
                    if (pushHistory) {
                        window.history.pushState({ url: parsedUrl.href }, '', parsedUrl.href);
                    }
                    updateActiveNav(parsedUrl);

                    if (parsedUrl.hash) {
                        var targetEl = document.querySelector(parsedUrl.hash);
                        if (targetEl) targetEl.scrollIntoView();
                        else window.scrollTo(0, 0);
                    } else {
                        window.scrollTo(0, 0);
                    }

                    document.body.classList.remove('is-leaving');
                    newMain.style.animation = 'none';
                    void newMain.offsetWidth;
                    newMain.style.animation = '';

                    initReveals();
                    updateScrollProgress();
                    isNavigating = false;
                })
                .catch(function () {
                    window.location.href = targetHref;
                });
        }

        window.addEventListener('pageshow', function () {
            document.body.classList.remove('is-leaving');
            isNavigating = false;
        });

        window.addEventListener('popstate', function () {
            if (!window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
                navigateFluidly(window.location.href, false);
            }
        });

        document.addEventListener('click', function (event) {
            if (event.defaultPrevented || event.button !== 0) return;
            if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
            if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;

            var link = event.target.closest('a[href]');
            if (!link) return;
            if (link.hasAttribute('download') || link.getAttribute('target') === '_blank') return;
            if (link.hasAttribute('data-bs-toggle') || link.classList.contains('add-to-cart') || link.classList.contains('open-info-product')) return;

            var href = link.getAttribute('href');
            if (!href || href.startsWith('#') || href.startsWith('mailto:') || href.startsWith('tel:') || href.startsWith('javascript:')) return;

            var url;
            try {
                url = new URL(link.href, window.location.href);
            } catch (e) {
                return;
            }
            if (url.origin !== window.location.origin) return;
            if (url.pathname.startsWith('/admin') || url.pathname === '/logout') return;
            if (url.pathname === window.location.pathname && url.search === window.location.search && url.hash) return;

            event.preventDefault();
            navigateFluidly(url.href, true);
        });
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
