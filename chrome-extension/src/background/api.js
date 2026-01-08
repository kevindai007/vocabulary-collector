import { getToken } from '../utils/auth.js';

const API_BASE_URL = 'http://localhost:8080';

export async function apiCall(endpoint, method = 'GET', body = null) {
    const token = await getToken();
    const headers = {
        'Content-Type': 'application/json',
    };

    if (token) {
        headers['Authorization'] = `Bearer ${token}`;
    }

    const config = {
        method,
        headers,
    };

    if (body) {
        config.body = JSON.stringify(body);
    }

    try {
        const response = await fetch(`${API_BASE_URL}${endpoint}`, config);
        if (response.status === 401) {
            // Token might be expired. Handle logout or refresh.
            // For now, just throw.
            throw new Error('Unauthorized');
        }
        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(`API Error: ${response.status} - ${errorText}`);
        }
        // Handle 204 No Content
        if (response.status === 204) {
            return null;
        }
        return await response.json();
    } catch (error) {
        console.error('API Call Failed:', error);
        throw error;
    }
}

export const VocabAPI = {
    saveVocab: (vocabData) => apiCall('/v1/vocab', 'POST', vocabData),
    syncVocab: (since) => apiCall(`/v1/vocab?since=${since || ''}`, 'GET'),
    // V2
    fetchList: (params) => {
        const query = new URLSearchParams(params).toString();
        return apiCall(`/v1/vocab?${query}`, 'GET');
    },
    batchUpdate: (updates) => apiCall('/v1/vocab/batch', 'POST', updates),
    getUserStats: () => apiCall('/v1/users/me/stats', 'GET'),
    getHeatmap: () => apiCall('/v1/stats/heatmap', 'GET'),
    getSources: () => apiCall('/v1/stats/sources', 'GET'),
    getExportUrl: () => `${API_BASE_URL}/v1/export/csv`, // Direct link for download

    loginGoogle: (idToken) => apiCall('/auth/google', 'POST', { idToken }),
    getMe: () => apiCall('/auth/me', 'GET')
};
