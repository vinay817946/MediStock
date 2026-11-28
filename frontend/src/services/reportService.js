import api from './api';

const download = async (path, filename) => {
  const response = await api.get(path, { responseType: 'blob' });
  const url = URL.createObjectURL(response.data);
  const link = document.createElement('a'); link.href = url; link.download = filename;
  document.body.appendChild(link); link.click(); link.remove(); URL.revokeObjectURL(url);
};

const reportService = {
  inventoryPdf: () => download('/api/reports/inventory.pdf', 'medistock-inventory.pdf'),
  inventoryExcel: () => download('/api/reports/inventory.xlsx', 'medistock-inventory.xlsx'),
  inventoryCsv: () => download('/api/reports/inventory.csv', 'medistock-inventory.csv'),
  movementCsv: () => download('/api/reports/movements.csv', 'medistock-stock-movements.csv'),
  purchaseCsv: () => download('/api/reports/purchases.csv', 'medistock-purchase-history.csv'),
};
export default reportService;
