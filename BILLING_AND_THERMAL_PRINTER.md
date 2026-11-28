# MediStock Billing & Thermal Receipt Guide

## What was added

- A Billing page at `/billing` for ADMIN, PHARMACIST and STAFF users.
- Medicine/batch selection from available, unexpired operational stock.
- Walk-in or named customer details, payment method, discount and an operator-entered tax/GST percentage.
- A persisted sales bill and bill-item snapshot in PostgreSQL.
- Stock deduction from the selected `medicine_stock` batch, a `StockMovement` ISSUE row, synchronized medicine-level `inventory` quantity, and immediate low-stock detection.
- A 58 mm receipt preview and browser print flow for small thermal printers.
- A notification bell, open-alert list and right-side toast popups. New database alerts are polled every 25 seconds while a user is signed in.

## Existing supplier stock-request workflow

The stock request function is for buying/restocking from a supplier. Its lifecycle is:

`REQUESTED -> APPROVED -> ORDERED -> PARTIALLY_RECEIVED -> RECEIVED`

Staff and pharmacists can raise a request. Admin approves it. Admin or pharmacist records the supplier order and receives one or more deliveries. Each delivery increases `medicine_stock`, updates the related `inventory` row, records a RECEIPT stock movement and reruns low-stock detection. Active duplicate requests for the same stock batch are blocked.

Billing is the opposite direction: it records a customer sale and decreases available stock.

## Database tables

Hibernate `ddl-auto=update` creates these additional tables on the next backend start:

- `sales_bills`: bill number, customer/payment details, subtotal, discount, taxable value, tax, total, operator and timestamp.
- `sales_bill_items`: immutable item snapshot, including stock batch ID/code/name, batch, quantity, unit price and line totals.

The bill items intentionally keep a snapshot rather than deriving old receipts from the live medicine catalogue. Updating a current catalogue price does not rewrite a previously saved receipt.

## Price and tax rules

- The customer selling price is read from `medicine.price` in the medicine catalogue.
- `medicine_stock.unit_price` remains the stock valuation / replenishment price and is used only as a fallback if a medicine catalogue row is missing.
- Discount and tax percentages are applied to each line and rounded to two decimal places with HALF_UP rounding.
- The tax/GST field starts at 0%. Enter the applicable rate for your products and business only after confirming the correct tax treatment/HSN rate. This feature does not determine statutory tax rates.
- Expired batches and sales exceeding available batch quantity are rejected by the backend.
- Payment methods currently supported are CASH, UPI, CARD and OTHER.

## Thermal receipt printing (58 mm)

1. Connect the F2C printer to the Windows computer. For USB or Bluetooth models, pair/connect it and install the printer driver supplied for the exact model.
2. In Windows **Settings -> Bluetooth & devices -> Printers & scanners**, confirm that the printer is installed and available. Print a Windows test page first.
3. Start MediStock and open **Billing**.
4. Add medicine batches, enter customer/payment details and save the bill.
5. Select **Print receipt** in the receipt preview.
6. In the browser print dialog, select the F2C printer, choose the 58 mm paper/roll setting (or the closest supported custom paper size), set scale to 100% / actual size, disable browser headers and footers, and print.

The web app uses the browser's normal print dialog and 58 mm receipt CSS. It does not silently send raw ESC/POS Bluetooth commands. This is the most portable approach when the printer is installed as a Windows printer. If the exact F2C variant is Bluetooth-only and does not expose a Windows printer driver, a model-specific ESC/POS bridge or vendor utility may be required.

## Run locally

Open two terminals.

**Backend (Java 21+):**

```powershell
cd MediStock-Team4\backend
.\mvnw.cmd spring-boot:run
```

Use your existing `.env` / environment variables for PostgreSQL and JWT. The backend defaults to `http://localhost:8082`.

**Frontend (Node.js):**

```powershell
cd MediStock-Team4\frontend
npm install
npm run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`). The frontend `.env.example` contains the API base URL setting.

## API

- `GET /api/billing` - most recent 100 bills
- `GET /api/billing/{id}` - one bill with saved line snapshots
- `POST /api/billing` - create a bill and deduct stock transactionally

Example request:

```json
{
  "customerName": "Walk-in customer",
  "customerPhone": "9876543210",
  "paymentMethod": "UPI",
  "discountPercent": 0,
  "taxPercent": 0,
  "items": [
    { "stockItemId": 1, "quantity": 2 }
  ]
}
```

A successful sale updates the bill tables, selected `medicine_stock` rows, `stock_movements`, related `inventory` totals, and low-stock alerts in one database transaction.

## Notes

- The new tables are created/updated by Hibernate on application startup; no manual SQL is needed with the current `ddl-auto=update` configuration.
- Test billing with a demo medicine and a small quantity before using it for live sales.
- Back up PostgreSQL before deploying schema changes to a production database.
