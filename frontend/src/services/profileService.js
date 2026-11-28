import api from './api';
const profileService = {
  async get() { return (await api.get('/api/profile')).data; },
  async update(name) { return (await api.put('/api/profile', { name })).data; },
  async changePassword(currentPassword, newPassword) { await api.post('/api/profile/change-password', { currentPassword, newPassword }); },
};
export default profileService;
