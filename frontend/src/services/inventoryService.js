import api from './api';

const inventoryService = {
  async getAll() {
    const response = await api.get('/api/inventory');
    return response.data;
  },
  async getById(id) {
    const response = await api.get(`/api/inventory/${id}`);
    return response.data;
  },
  async create(payload) {
    const response = await api.post('/api/inventory', payload);
    return response.data;
  },
  async updateStock(id, quantity) {
    const response = await api.put(`/api/inventory/${id}/stock`, { quantity });
    return response.data;
  },
};

export default inventoryService;
