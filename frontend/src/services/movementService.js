import api from './api';
const movementService = { async getAll(stockItemId) { return (await api.get('/api/stock-movements', { params: stockItemId ? { stockItemId } : {} })).data; } };
export default movementService;
