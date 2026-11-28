import api from './api';

const medicineService = {
  async getAll(search = '') {
    const response = await api.get('/api/medicines', { params: search ? { search } : {} });
    return response.data;
  },
  async getById(id) {
    const response = await api.get(`/api/medicines/${id}`);
    return response.data;
  },
  async create(payload) {
    const response = await api.post('/api/medicines', payload);
    return response.data;
  },
  async update(id, payload) {
    const response = await api.put(`/api/medicines/${id}`, payload);
    return response.data;
  },
  async remove(id) {
    await api.delete(`/api/medicines/${id}`);
  },
};

export default medicineService;
