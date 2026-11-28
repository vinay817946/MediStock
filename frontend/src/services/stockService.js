import api from './api';

const stockService = {
  async getAll() {
    const response = await api.get('/api/stock');
    return response.data;
  },
  async create(data) { return (await api.post('/api/stock', data)).data; },
  async update(id, data) { return (await api.put(`/api/stock/${id}`, data)).data; },
  async remove(id) { await api.delete(`/api/stock/${id}`); },
  async updateQuantity(id, quantity) {
    const response = await api.patch(`/api/stock/${id}`, { quantity });
    return response.data;
  },
  async refreshAlerts() {
    await api.post('/api/stock/refresh-alerts');
  },
};

export default stockService;
