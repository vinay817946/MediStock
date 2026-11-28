import api from './api';

const billingService = {
  async getAll() {
    return (await api.get('/api/billing')).data;
  },
  async getById(id) {
    return (await api.get(`/api/billing/${id}`)).data;
  },
  async create(payload) {
    return (await api.post('/api/billing', payload)).data;
  },
};

export default billingService;
