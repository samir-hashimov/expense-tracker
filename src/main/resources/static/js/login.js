(() => {
    'use strict';

    // Artıq giriş edibsə birbaşa əsas səhifəyə
    if (Auth.refresh) {
        location.replace('index.html');
        return;
    }

    const alertBox = document.getElementById('authAlert');

    function showError(err) {
        alertBox.textContent = '';
        const title = document.createElement('div');
        title.textContent = err.message || 'Something went wrong';
        alertBox.appendChild(title);

        if (err.details && typeof err.details === 'object') {
            const ul = document.createElement('ul');
            ul.className = 'mb-0 mt-1';
            Object.values(err.details).forEach(msg => {
                const li = document.createElement('li');
                li.textContent = msg;
                ul.appendChild(li);
            });
            alertBox.appendChild(ul);
        }
        alertBox.classList.remove('d-none');
    }

    async function submit(form, path, body) {
        const btn = form.querySelector('button[type="submit"]');
        btn.disabled = true;
        alertBox.classList.add('d-none');
        try {
            const data = await request(path, {method: 'POST', body, auth: false});
            Auth.save(data);
            location.replace('index.html');
        } catch (err) {
            showError(err);
        } finally {
            btn.disabled = false;
        }
    }

    document.getElementById('loginForm').addEventListener('submit', e => {
        e.preventDefault();
        submit(e.target, '/api/auth/login', {
            email: document.getElementById('loginEmail').value.trim(),
            password: document.getElementById('loginPassword').value
        });
    });

    document.getElementById('registerForm').addEventListener('submit', e => {
        e.preventDefault();
        submit(e.target, '/api/auth/register', {
            fullName: document.getElementById('regName').value.trim(),
            email: document.getElementById('regEmail').value.trim(),
            password: document.getElementById('regPassword').value
        });
    });

    // Tab dəyişəndə köhnə xəta mesajını gizlət
    document.querySelectorAll('[data-bs-toggle="pill"]').forEach(btn =>
        btn.addEventListener('shown.bs.tab', () => alertBox.classList.add('d-none')));
})();