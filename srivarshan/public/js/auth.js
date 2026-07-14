let selectedRole = 'FIELD_TESTER';

// Global Toast helper
function showToast(message, type = 'success') {
    const container = document.getElementById('toast-container');
    if (!container) return;
    
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.innerHTML = `
        <span>${message}</span>
        <span style="cursor:pointer; margin-left: 15px; opacity:0.8; font-weight:700;" onclick="this.parentElement.remove()">&times;</span>
    `;
    
    container.appendChild(toast);
    
    setTimeout(() => {
        toast.style.opacity = '0';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}

// Redirect checking
document.addEventListener('DOMContentLoaded', () => {
    const user = JSON.parse(localStorage.getItem('currentUser'));
    const path = window.location.pathname;
    const isLoginPage = path.endsWith('login.html') || path.endsWith('login') || (!path.endsWith('index.html') && !path.endsWith('index') && path === '/login.html');
    
    // Fallback detection if path ends with "/"
    const isRoot = path === '/' || path.endsWith('/');
    
    if (isLoginPage) {
        if (user) {
            window.location.href = 'index.html';
        }
    } else if (!isLoginPage && !isRoot) {
        if (!user) {
            window.location.href = 'login.html';
        } else {
            const nameEl = document.getElementById('user-display-name');
            const roleEl = document.getElementById('user-display-role');
            if (nameEl) nameEl.textContent = user.name;
            if (roleEl) roleEl.textContent = user.role === 'ADMIN' ? 'Administrator' : 'Field Tester';
        }
    } else if (isRoot) {
        if (!user) {
            window.location.href = 'login.html';
        } else {
            // Already on index.html by routing, set text
            const nameEl = document.getElementById('user-display-name');
            const roleEl = document.getElementById('user-display-role');
            if (nameEl) nameEl.textContent = user.name;
            if (roleEl) roleEl.textContent = user.role === 'ADMIN' ? 'Administrator' : 'Field Tester';
        }
    }
});

function switchTab(tab) {
    const tabLogin = document.getElementById('tab-login');
    const tabRegister = document.getElementById('tab-register');
    const formLogin = document.getElementById('form-login');
    const formRegister = document.getElementById('form-register');
    
    if (!tabLogin || !tabRegister || !formLogin || !formRegister) return;
    
    if (tab === 'login') {
        tabLogin.classList.add('active');
        tabRegister.classList.remove('active');
        formLogin.classList.add('active');
        formRegister.classList.remove('active');
    } else {
        tabLogin.classList.remove('active');
        tabRegister.classList.add('active');
        formLogin.classList.remove('active');
        formRegister.classList.add('active');
    }
}

function selectRole(role) {
    selectedRole = role;
    const roleTester = document.getElementById('role-tester');
    const roleAdmin = document.getElementById('role-admin');
    const radioTester = document.getElementById('radio-tester');
    const radioAdmin = document.getElementById('radio-admin');
    
    if (!roleTester || !roleAdmin) return;
    
    if (role === 'FIELD_TESTER') {
        roleTester.classList.add('selected');
        roleAdmin.classList.remove('selected');
        if (radioTester) radioTester.checked = true;
    } else {
        roleTester.classList.remove('selected');
        roleAdmin.classList.add('selected');
        if (radioAdmin) radioAdmin.checked = true;
    }
}

async function handleLogin(event) {
    event.preventDefault();
    const usernameEl = document.getElementById('login-username');
    const passwordEl = document.getElementById('login-password');
    const submitBtn = document.getElementById('btn-login-submit');
    
    if (!usernameEl || !passwordEl || !submitBtn) return;
    
    const username = usernameEl.value.trim();
    const password = passwordEl.value;
    
    submitBtn.disabled = true;
    submitBtn.textContent = 'Signing In...';
    
    try {
        const response = await API.login(username, password);
        showToast('Welcome back, ' + response.user.name + '!', 'success');
        localStorage.setItem('currentUser', JSON.stringify(response.user));
        
        setTimeout(() => {
            window.location.href = 'index.html';
        }, 1000);
    } catch (error) {
        showToast(error.message || 'Login failed. Please check credentials.', 'error');
        submitBtn.disabled = false;
        submitBtn.textContent = 'Sign In';
    }
}

async function handleRegister(event) {
    event.preventDefault();
    const nameEl = document.getElementById('register-name');
    const usernameEl = document.getElementById('register-username');
    const passwordEl = document.getElementById('register-password');
    const submitBtn = document.getElementById('btn-register-submit');
    
    if (!nameEl || !usernameEl || !passwordEl || !submitBtn) return;
    
    const name = nameEl.value.trim();
    const username = usernameEl.value.trim();
    const password = passwordEl.value;
    
    submitBtn.disabled = true;
    submitBtn.textContent = 'Registering...';
    
    try {
        const response = await API.register(username, password, name, selectedRole);
        showToast('Registration successful! Please sign in.', 'success');
        
        // Reset and switch to login tab
        nameEl.value = '';
        usernameEl.value = '';
        passwordEl.value = '';
        
        setTimeout(() => {
            switchTab('login');
            submitBtn.disabled = false;
            submitBtn.textContent = 'Create Account';
        }, 1200);
    } catch (error) {
        showToast(error.message || 'Registration failed', 'error');
        submitBtn.disabled = false;
        submitBtn.textContent = 'Create Account';
    }
}

function handleLogout() {
    localStorage.removeItem('currentUser');
    window.location.href = 'login.html';
}
