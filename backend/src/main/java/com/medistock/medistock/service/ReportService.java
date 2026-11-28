package com.medistock.medistock.service;

import com.medistock.medistock.entity.MedicineStock;
import com.medistock.medistock.entity.StockMovement;
import com.medistock.medistock.entity.StockRequest;
import com.medistock.medistock.repository.MedicineStockRepository;
import com.medistock.medistock.repository.StockMovementRepository;
import com.medistock.medistock.repository.StockRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class ReportService {
    private final MedicineStockRepository stockRepository;
    private final StockMovementRepository movementRepository;
    private final StockRequestRepository requestRepository;
    public ReportService(MedicineStockRepository stockRepository, StockMovementRepository movementRepository,
                         StockRequestRepository requestRepository) {
        this.stockRepository = stockRepository; this.movementRepository = movementRepository; this.requestRepository = requestRepository;
    }

    @Transactional(readOnly = true)
    public byte[] inventoryCsv() {
        StringBuilder out = new StringBuilder("Code,Medicine,Category,Batch,Supplier,Quantity,Reorder Level,Unit,Manufactured,Expiry,Unit Price,Stock Status\n");
        for (MedicineStock s : stockRepository.findAllByOrderByMedicineNameAsc()) {
            row(out, s.getMedicineCode(), s.getMedicineName(), s.getCategory(), s.getBatchNumber(), s.getSupplierName(),
                    s.getQuantity(), s.getReorderLevel(), s.getUnit(), s.getManufacturingDate(), s.getExpiryDate(),
                    s.getUnitPrice(), stockStatus(s));
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public byte[] movementsCsv() {
        StringBuilder out = new StringBuilder("Date,Code,Medicine,Type,Before,Change,After,Reason,Performed By\n");
        for (StockMovement m : movementRepository.findTop500ByOrderByCreatedAtDesc()) {
            row(out, m.getCreatedAt(), m.getMedicineCode(), m.getMedicineName(), m.getType(), m.getQuantityBefore(),
                    m.getQuantityChange(), m.getQuantityAfter(), m.getReason(), m.getPerformedBy());
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public byte[] purchasesCsv() {
        StringBuilder out = new StringBuilder("Requested At,Medicine,Supplier,Requested,Received,Pending,Unit,Status,Requested By,Approved By,Ordered By,Received By\n");
        for (StockRequest r : requestRepository.findAllByOrderByRequestedAtDesc()) {
            row(out, r.getRequestedAt(), r.getMedicineName(), r.getSupplierName(), r.getRequestedQuantity(),
                    r.getReceivedQuantity(), Math.max(0, r.getRequestedQuantity() - r.getReceivedQuantity()), r.getUnit(),
                    r.getStatus(), r.getRequestedBy(), r.getApprovedBy(), r.getOrderedBy(), r.getReceivedBy());
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public byte[] inventoryXlsx() {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(List.of("Code", "Medicine", "Category", "Batch", "Supplier", "Quantity", "Reorder Level", "Unit", "Manufactured", "Expiry", "Unit Price", "Stock Status"));
        for (MedicineStock s : stockRepository.findAllByOrderByMedicineNameAsc()) {
            rows.add(Arrays.asList(s.getMedicineCode(), s.getMedicineName(), s.getCategory(), s.getBatchNumber(), s.getSupplierName(),
                    s.getQuantity(), s.getReorderLevel(), s.getUnit(), s.getManufacturingDate(), s.getExpiryDate(), s.getUnitPrice(), stockStatus(s)));
        }
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream(); ZipOutputStream zip = new ZipOutputStream(bytes)) {
            entry(zip, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>");
            entry(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            entry(zip, "xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Inventory\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            entry(zip, "xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/></Relationships>");
            StringBuilder sheet = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
            for (int r = 0; r < rows.size(); r++) {
                sheet.append("<row r=\"").append(r + 1).append("\">");
                List<Object> cells = rows.get(r);
                for (int c = 0; c < cells.size(); c++) {
                    String ref = column(c) + (r + 1); Object value = cells.get(c);
                    if (value instanceof Number) sheet.append("<c r=\"").append(ref).append("\"><v>").append(value).append("</v></c>");
                    else sheet.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t>").append(xml(value)).append("</t></is></c>");
                }
                sheet.append("</row>");
            }
            sheet.append("</sheetData></worksheet>"); entry(zip, "xl/worksheets/sheet1.xml", sheet.toString()); zip.finish(); return bytes.toByteArray();
        } catch (IOException ex) { throw new IllegalStateException("Could not generate Excel report", ex); }
    }

    @Transactional(readOnly = true)
    public byte[] inventoryPdf() {
        List<String> lines = new ArrayList<>();
        lines.add("MediStock Inventory Report - " + LocalDate.now());
        lines.add("Code       Medicine                         Qty   Reorder  Status        Expiry");
        for (MedicineStock s : stockRepository.findAllByOrderByMedicineNameAsc()) {
            lines.add(String.format("%-10s %-32s %5d %7d  %-12s %s", cut(s.getMedicineCode(), 10), cut(s.getMedicineName(), 32),
                    s.getQuantity(), s.getReorderLevel(), stockStatus(s), Objects.toString(s.getExpiryDate(), "-")));
        }
        return simplePdf(lines);
    }

    private byte[] simplePdf(List<String> lines) {
        StringBuilder stream = new StringBuilder("BT /F1 10 Tf 40 800 Td 13 TL ");
        for (int i = 0; i < Math.min(lines.size(), 55); i++) {
            if (i > 0) stream.append("T* ");
            stream.append('(').append(pdf(lines.get(i))).append(") Tj ");
        }
        stream.append("ET");
        List<String> objects = List.of(
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 5 0 R >> >> /Contents 4 0 R >>",
                "<< /Length " + stream.toString().getBytes(StandardCharsets.US_ASCII).length + " >>\nstream\n" + stream + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>");
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII)); List<Integer> offsets = new ArrayList<>();
            for (int i = 0; i < objects.size(); i++) { offsets.add(out.size()); out.write(((i + 1) + " 0 obj\n" + objects.get(i) + "\nendobj\n").getBytes(StandardCharsets.US_ASCII)); }
            int xref = out.size(); out.write(("xref\n0 " + (objects.size() + 1) + "\n0000000000 65535 f \n").getBytes(StandardCharsets.US_ASCII));
            for (int offset : offsets) out.write(String.format("%010d 00000 n \n", offset).getBytes(StandardCharsets.US_ASCII));
            out.write(("trailer << /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF").getBytes(StandardCharsets.US_ASCII)); return out.toByteArray();
        } catch (IOException ex) { throw new IllegalStateException("Could not generate PDF report", ex); }
    }

    private void row(StringBuilder out, Object... values) { for (int i = 0; i < values.length; i++) { if (i > 0) out.append(','); out.append('"').append(Objects.toString(values[i], "").replace("\"", "\"\"")).append('"'); } out.append('\n'); }
    private String stockStatus(MedicineStock s) { return s.getQuantity() <= 0 ? "OUT_OF_STOCK" : s.getQuantity() <= s.getReorderLevel() ? "LOW_STOCK" : "OPTIMAL"; }
    private void entry(ZipOutputStream zip, String name, String text) throws IOException { zip.putNextEntry(new ZipEntry(name)); zip.write(text.getBytes(StandardCharsets.UTF_8)); zip.closeEntry(); }
    private String column(int n) { return String.valueOf((char) ('A' + n)); }
    private String xml(Object value) { return Objects.toString(value, "").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }
    private String pdf(String value) { return value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").replaceAll("[^\\x20-\\x7E]", "?"); }
    private String cut(String value, int max) { String v = Objects.toString(value, ""); return v.length() <= max ? v : v.substring(0, max); }
}
