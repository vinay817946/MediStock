import api from './api';
const analyticsService = { async get() { return (await api.get('/api/analytics')).data; } };
export default analyticsService;
