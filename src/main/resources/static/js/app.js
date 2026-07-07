(function initTheme() {
  const savedTheme = localStorage.getItem('epis-theme') || 'light';
  document.documentElement.dataset.theme = savedTheme === 'dark' ? 'dark' : 'light';
})();

document.addEventListener('DOMContentLoaded', () => {
  updateToggleButtons();
  startSystemClock();
  initLoginForm();

  document.querySelectorAll('[data-ui-action]').forEach((button) => {
    button.addEventListener('click', () => {
      const action = button.dataset.uiAction;
      if (action === 'contrast') {
        const next = document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark';
        document.documentElement.dataset.theme = next;
        localStorage.setItem('epis-theme', next);
        updateToggleButtons();
      }
      if (action === 'settings') {
        const drawer = document.getElementById('settingsDrawer');
        if (drawer) {
          drawer.classList.toggle('open');
          drawer.setAttribute('aria-hidden', drawer.classList.contains('open') ? 'false' : 'true');
        }
      }
    });
  });

  const drawer = document.getElementById('settingsDrawer');
  if (drawer) {
    drawer.addEventListener('click', (event) => {
      if (event.target === drawer) {
        drawer.classList.remove('open');
        drawer.setAttribute('aria-hidden', 'true');
      }
    });
  }

});

function updateToggleButtons() {
  const isDark = document.documentElement.dataset.theme === 'dark';
  document.querySelectorAll('[data-ui-action="contrast"]').forEach(btn => {
    btn.textContent = isDark ? 'Modo claro' : 'Modo oscuro';
    btn.setAttribute('aria-label', isDark ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro');
    btn.setAttribute('title', isDark ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro');
  });
}

function startSystemClock() {
  const clock = document.getElementById('systemClock');
  const date = document.getElementById('systemDate');
  if (!clock || !date) { return; }

  const render = () => {
    const now = new Date();
    clock.textContent = now.toLocaleTimeString('es-PE', {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    });
    date.textContent = now.toLocaleDateString('es-PE', {
      weekday: 'short',
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    });
  };

  render();
  setInterval(render, 1000);
}

function initLoginForm() {
  const form = document.getElementById('loginForm');
  if (!form) { return; }

  const username = document.getElementById('loginUsername');
  const password = document.getElementById('loginPassword');
  const toggle = document.querySelector('[data-password-toggle]');
  const usernameHelp = document.getElementById('loginUsernameHelp');
  const capsWarning = document.getElementById('capsLockWarning');
  const submit = document.querySelector('[data-login-submit]');

  if (username) {
    let usernameTouched = false;
    const normalizeUsername = () => {
      const start = username.selectionStart;
      const end = username.selectionEnd;
      username.value = username.value.toLowerCase();
      if (document.activeElement === username && start !== null && end !== null) {
        username.setSelectionRange(start, end);
      }
    };
    const updateUsernameHelp = () => {
      if (!usernameHelp) { return; }
      usernameHelp.hidden = !usernameTouched || !username.matches(':focus') || username.checkValidity();
    };
    username.addEventListener('input', () => {
      usernameTouched = true;
      normalizeUsername();
      updateUsernameHelp();
    });
    username.addEventListener('focus', () => {
      usernameTouched = true;
      updateUsernameHelp();
    });
    username.addEventListener('blur', () => {
      username.value = username.value.trim().toLowerCase();
      updateUsernameHelp();
    });
  }

  if (password && toggle) {
    toggle.addEventListener('click', () => {
      const isHidden = password.type === 'password';
      password.type = isHidden ? 'text' : 'password';
      toggle.setAttribute('aria-label', isHidden ? 'Ocultar contrasena' : 'Mostrar contrasena');
      toggle.setAttribute('title', isHidden ? 'Ocultar contrasena' : 'Mostrar contrasena');
      toggle.setAttribute('aria-pressed', String(isHidden));
      password.focus();
    });
  }

  if (password && capsWarning) {
    const updateCapsWarning = (event) => {
      capsWarning.hidden = !event.getModifierState || !event.getModifierState('CapsLock');
    };
    password.addEventListener('keydown', updateCapsWarning);
    password.addEventListener('keyup', updateCapsWarning);
  }

  form.addEventListener('submit', () => {
    if (username) {
      username.value = username.value.trim().toLowerCase();
    }
    if (submit) {
      submit.disabled = true;
      submit.textContent = 'Ingresando...';
    }
  });
}
