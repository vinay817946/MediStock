# MediStock Team 4 - Completed Working Workflow

## Seeded demo data
- 20 medicines with matching Medicine Catalogue, Inventory Control and Stock Tracking records.
- 12 therapeutic categories: Analgesic, Antibiotic, Antihistamine, Antidiabetic, Rehydration, Gastrointestinal, Cardiovascular, Respiratory, Topical Analgesic, Supplement, Antiemetic, Thyroid, Antifungal.
- 5 suppliers.
- Low-stock/out-of-stock alerts are generated automatically at startup.
- 1 seeded supplier stock request for Amoxicillin to demonstrate the approval/order workflow immediately.

## Alert workflow
1. Stock at/below reorder level creates LOW_STOCK automatically.
2. Quantity 0 creates OUT_OF_STOCK / CRITICAL automatically.
3. Staff/Admin/Pharmacist can acknowledge an open alert.
4. Any active low-stock alert can create a supplier stock request from the Alerts page.
5. Pharmacist/Admin can resolve alerts.
6. When received stock moves the item above the reorder level, the stock detector automatically resolves the stock alert.

## Supplier stock request workflow
REQUESTED -> APPROVED -> ORDERED -> PARTIALLY_RECEIVED -> RECEIVED

- Staff: can raise REQUESTED replenishment requests.
- Pharmacist: can raise requests, place orders, receive full/partial deliveries, adjust stock, resolve alerts.
- Admin: all capabilities plus explicit approval, cancel/delete operations, supplier CRUD and medicine deletion.
- A stock request is linked to the medicine's assigned supplier.
- Duplicate active requests for the same medicine are blocked.
- Partial delivery is supported.
- Receiving a delivery increments both operational `medicine_stock` and linked `inventory` quantity.
- Alert detection runs immediately after receiving stock.

## Important API endpoints
- `GET /api/stock-requests`
- `POST /api/stock-requests`
- `PATCH /api/stock-requests/{id}/approve`
- `PATCH /api/stock-requests/{id}/order`
- `PATCH /api/stock-requests/{id}/receive`
- `PATCH /api/stock-requests/{id}/cancel`
- `DELETE /api/stock-requests/{id}`
- `GET /api/alerts`
- `PATCH /api/alerts/{id}/acknowledge`
- `PATCH /api/alerts/{id}/resolve`
- `POST /api/stock/refresh-alerts`

## PostgreSQL tables added/used
- roles
- users
- medicine
- inventory
- medicine_stock
- suppliers
- alerts
- stock_requests

Hibernate `ddl-auto=update` creates `stock_requests` automatically when the backend starts.

## Customer billing workflow (added)

- Billing is a separate customer-sales workflow at `/billing`.
- Staff, Pharmacist and Admin can create/view bills.
- Medicine selling prices come from the Medicine Catalogue (`medicine.price`); batch `medicine_stock.unit_price` remains inventory valuation/replenishment cost.
- A sale saves a bill header and immutable item snapshots in `sales_bills` and `sales_bill_items`.
- The backend locks selected stock rows, rejects expired batches/insufficient quantities, deducts stock, records ISSUE movements, synchronizes the medicine-level inventory total across batches and immediately rechecks low-stock alerts.
- Receipts support a 58 mm thermal print layout through the browser print dialog. The F2C printer must be installed as a Windows printer with its correct 58 mm roll/paper driver setting.
- Discount/tax rates are operator-entered and default to 0%; verify applicable GST/HSN rules before live use.

## Notification popups (added)

- The app shell polls open database alerts every 25 seconds.
- The notification bell shows open-alert count and a recent-alert panel.
- New alerts are shown as dismissible right-side toast popups and link to the Alerts page.
