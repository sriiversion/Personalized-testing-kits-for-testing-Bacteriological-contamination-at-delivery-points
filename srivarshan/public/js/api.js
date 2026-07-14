const API_BASE = '/api';

const API = {
    async request(endpoint, options = {}) {
        const url = `${API_BASE}${endpoint}`;
        const headers = {
            'Content-Type': 'application/json',
            ...options.headers
        };

        const config = {
            ...options,
            headers
        };

        try {
            const response = await fetch(url, config);
            const data = await response.json();
            if (!response.ok) {
                throw new Error(data.message || 'Request failed');
            }
            return data;
        } catch (error) {
            console.error(`API Error on ${endpoint}:`, error);
            throw error;
        }
    },

    login(username, password) {
        return this.request('/auth/login', {
            method: 'POST',
            body: JSON.stringify({ username, password })
        });
    },

    register(username, password, name, role) {
        return this.request('/auth/register', {
            method: 'POST',
            body: JSON.stringify({ username, password, name, role })
        });
    },

    listKits() {
        return this.request('/kits/list', { method: 'GET' });
    },

    createKit(kitType, pathogenTested) {
        return this.request('/kits/create', {
            method: 'POST',
            body: JSON.stringify({ kitType, pathogenTested })
        });
    },

    assignKit(serialNumber, assignedPoint) {
        return this.request('/kits/assign', {
            method: 'POST',
            body: JSON.stringify({ serialNumber, assignedPoint })
        });
    },

    listLogs() {
        return this.request('/logs/list', { method: 'GET' });
    },

    createLog(logData) {
        return this.request('/logs/create', {
            method: 'POST',
            body: JSON.stringify(logData)
        });
    }
};
