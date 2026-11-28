import api from './api';
const userService = {
  async getAll(){ return (await api.get('/api/admin/users')).data; },
  async changeRole(id,role){ return (await api.patch(`/api/admin/users/${id}/role`,{role})).data; },
  async resetPassword(id){ return (await api.post(`/api/admin/users/${id}/reset-password`)).data; },
};
export default userService;
