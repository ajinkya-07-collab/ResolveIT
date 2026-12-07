import { api, resetCsrf } from './api.js';
import { submit, toast } from './components.js';

const register = document.body.dataset.mode === 'register';
const form = document.querySelector('form');
submit(form, async data => {
    if (register) await api('/api/auth/register', { method: 'POST', body: data, publicRequest: true });
    await api('/api/auth/login', { method: 'POST', body: new URLSearchParams({
        email: data.email.trim().toLowerCase(), password: data.password
    }), publicRequest: true });
    resetCsrf();
    const user = await api('/api/auth/me');
    location.assign('/' + user.role.toLowerCase() + '/index.html');
});
if (new URLSearchParams(location.search).has('expired')) toast('Sign in to continue.');
