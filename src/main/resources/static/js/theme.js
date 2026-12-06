(function () {
    const STORAGE_KEY = "canvia-ats-theme";

    function getSavedTheme() {
        try {
            const saved = localStorage.getItem(STORAGE_KEY);
            if (saved === "dark" || saved === "light") {
                return saved;
            }
        } catch (e) {
            // Si el navegador bloquea localStorage, usar tema claro por defecto
        }
        return "light";
    }

    function updateButtons(theme) {
        const isDark = theme === "dark";
        document.querySelectorAll("[data-theme-toggle]").forEach(function (btn) {
            btn.setAttribute("aria-pressed", String(isDark));
            btn.setAttribute("title", isDark ? "Cambiar a modo claro" : "Cambiar a modo oscuro");
            btn.setAttribute("aria-label", isDark ? "Cambiar a modo claro" : "Cambiar a modo oscuro");

            const icon = btn.querySelector(".theme-toggle-icon");
            if (icon) {
                icon.className = isDark
                    ? "bi bi-sun-fill theme-toggle-icon"
                    : "bi bi-moon-stars-fill theme-toggle-icon";
            }

            const label = btn.querySelector(".theme-toggle-label");
            if (label) {
                const isFloating = btn.classList.contains("theme-toggle-floating");
                if (isFloating) {
                    label.textContent = isDark ? "Modo claro" : "Modo oscuro";
                } else {
                    label.textContent = isDark ? "Claro" : "Oscuro";
                }
            }
        });
    }

    function applyTheme(theme) {
        const normalized = theme === "dark" ? "dark" : "light";
        document.documentElement.setAttribute("data-bs-theme", normalized);
        document.documentElement.style.colorScheme = normalized;
        updateButtons(normalized);
    }

    function toggleTheme() {
        const current = document.documentElement.getAttribute("data-bs-theme") === "dark" ? "dark" : "light";
        const next = current === "dark" ? "light" : "dark";
        try {
            localStorage.setItem(STORAGE_KEY, next);
        } catch (e) {
            // Si el almacenamiento está bloqueado, aplicar solo en la sesión actual
        }
        applyTheme(next);
    }

    // Aplicar tema inmediatamente antes de renderizar el body
    applyTheme(getSavedTheme());

    document.addEventListener("DOMContentLoaded", function () {
        updateButtons(getSavedTheme());
        document.querySelectorAll("[data-theme-toggle]").forEach(function (btn) {
            btn.addEventListener("click", toggleTheme);
        });
    });

    // Sincronizar si el usuario cambia el tema en otra pestaña abierta
    window.addEventListener("storage", function (event) {
        if (event.key === STORAGE_KEY && (event.newValue === "dark" || event.newValue === "light")) {
            applyTheme(event.newValue);
        }
    });
})();