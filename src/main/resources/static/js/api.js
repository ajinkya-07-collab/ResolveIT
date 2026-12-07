let csrf;

export function resetCsrf() { csrf = undefined; }

export async function api(url, { method = 'GET', body, publicRequest = false } = {}) {
    const headers = { Accept: 'application/json' };
    let response;
    try {
        if (method !== 'GET') {
            csrf ??= await api('/api/auth/csrf', { publicRequest: true });
            headers[csrf.headerName] = csrf.token;
        }
        if (body instanceof URLSearchParams) {
            headers['Content-Type'] = 'application/x-www-form-urlencoded';
        } else if (body !== undefined) {
            headers['Content-Type'] = 'application/json';
            body = JSON.stringify(body);
        }
        response = await fetch(url, { method, body, headers, credentials: 'same-origin' });
    } catch (error) {
        if (error instanceof TypeError) throw new Error('Connection unavailable. Try again.');
        throw error;
    }
    if (response.status === 401 && !publicRequest) {
        location.assign('/login.html?expired=1');
        throw new Error('Sign in to continue.');
    }
    if (response.status === 403) resetCsrf();
    if (response.status === 204) return null;
    const data = await response.json().catch(() => null);
    if (!response.ok) throw new Error(data?.message || ('Request failed (' + response.status + ').'));
    return data;
}
