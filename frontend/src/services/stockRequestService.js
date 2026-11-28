import api from './api';

const stockRequestService = {
  async getAll() { return (await api.get('/api/stock-requests')).data; },
  async create(payload) { return (await api.post('/api/stock-requests', payload)).data; },
  async approve(id) { return (await api.patch(`/api/stock-requests/${id}/approve`)).data; },
  async order(id) { return (await api.patch(`/api/stock-requests/${id}/order`)).data; },
  async receive(id, receivedQuantity) { return (await api.patch(`/api/stock-requests/${id}/receive`, { receivedQuantity })).data; },
  async cancel(id) { return (await api.patch(`/api/stock-requests/${id}/cancel`)).data; },
  async remove(id) { await api.delete(`/api/stock-requests/${id}`); },
};

export default stockRequestService;
