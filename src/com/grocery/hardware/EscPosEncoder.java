package com.grocery.hardware;

import com.grocery.model.Bill;
import com.grocery.model.BillItem;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

/**
 * ESC/POS Thermal Receipt Printer Raw Byte Protocol Encoder.
 * Translates finalized Bill objects into raw binary control byte streams
 * adhering to Epson ESC/POS standards as specified in PPT Slide 8 and Slide 9.
 *
 * Implements hardware commands:
 * - ESC @       (0x1B, 0x40)        : Hardware Reset & Initialize
 * - ESC a n     (0x1B, 0x61, n)     : Text Justification (0=Left, 1=Center, 2=Right)
 * - ESC E n     (0x1B, 0x45, n)     : Emphasized / Bold Typography
 * - ESC ! n     (0x1B, 0x21, n)     : Character Sizing (Double Width/Height)
 * - GS h n      (0x1D, 0x68, n)     : Barcode Height Setting
 * - GS w n      (0x1D, 0x77, n)     : Barcode Module Width
 * - GS H n      (0x1D, 0x48, n)     : HRI Human-Readable Text Position
 * - GS k m d... (0x1D, 0x6B, ...)   : Code128 Thermal Barcode Generation
 * - ESC d n     (0x1B, 0x64, n)     : Print and Feed n lines
 * - GS V m n    (0x1D, 0x56, 0x42)  : Automatic Paper Cutter Trigger
 */
public class EscPosEncoder {

    // Common ESC/POS Command Constants
    public static final byte[] CMD_INIT = new byte[]{0x1B, 0x40};
    public static final byte[] CMD_ALIGN_LEFT = new byte[]{0x1B, 0x61, 0x00};
    public static final byte[] CMD_ALIGN_CENTER = new byte[]{0x1B, 0x61, 0x01};
    public static final byte[] CMD_ALIGN_RIGHT = new byte[]{0x1B, 0x61, 0x02};

    public static final byte[] CMD_BOLD_ON = new byte[]{0x1B, 0x45, 0x01};
    public static final byte[] CMD_BOLD_OFF = new byte[]{0x1B, 0x45, 0x00};

    public static final byte[] CMD_DOUBLE_SIZE_ON = new byte[]{0x1B, 0x21, 0x30}; // Double height & width
    public static final byte[] CMD_DOUBLE_SIZE_OFF = new byte[]{0x1B, 0x21, 0x00};

    public static final byte[] CMD_PAPER_CUT = new byte[]{0x1D, 0x56, 0x42, 0x00}; // GS V 'B' 0 (Feed and cut)

    private static final int LINE_WIDTH = 42; // Standard 80mm thermal receipt width in chars

    public EscPosEncoder() {}

    /**
     * Encodes a complete Bill into an ESC/POS binary command stream.
     */
    public byte[] encodeReceipt(Bill bill, String storeName, String address, String phone) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        // 1. Initialize Printer
        out.write(CMD_INIT);

        // 2. Header: Centered & Emphasized Store Title
        out.write(CMD_ALIGN_CENTER);
        out.write(CMD_DOUBLE_SIZE_ON);
        out.write(CMD_BOLD_ON);
        out.write((storeName + "\n").getBytes(StandardCharsets.US_ASCII));
        out.write(CMD_DOUBLE_SIZE_OFF);
        out.write(CMD_BOLD_OFF);

        // Address & Subtitle
        out.write((address + "\n").getBytes(StandardCharsets.US_ASCII));
        out.write(("Phone: " + phone + " | GSTIN: 36ABCDE1234F1Z5\n").getBytes(StandardCharsets.US_ASCII));
        out.write(("GCET CSE | II B.Tech I Sem PBL | T. Nischal\n").getBytes(StandardCharsets.US_ASCII));
        out.write(separatorLine('=').getBytes(StandardCharsets.US_ASCII));

        // 3. Invoice Metadata (Left Aligned)
        out.write(CMD_ALIGN_LEFT);
        out.write(CMD_BOLD_ON);
        out.write(("TAX INVOICE: #" + bill.getBillId() + "\n").getBytes(StandardCharsets.US_ASCII));
        out.write(CMD_BOLD_OFF);

        String dateStr = bill.getTimestamp() != null ?
                bill.getTimestamp().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss")) : "N/A";
        out.write(("Date/Time : " + dateStr + "\n").getBytes(StandardCharsets.US_ASCII));
        out.write(("Cashier   : " + bill.getCashierUsername() + "\n").getBytes(StandardCharsets.US_ASCII));
        if (bill.getCustomerIdentifier() != null && !bill.getCustomerIdentifier().trim().isEmpty()) {
            out.write(("Customer  : " + bill.getCustomerIdentifier() + "\n").getBytes(StandardCharsets.US_ASCII));
        }
        out.write(separatorLine('-').getBytes(StandardCharsets.US_ASCII));

        // 4. Line Items Table Header
        out.write(formatColumns("Item Description", "Qty", "Price", "Total").getBytes(StandardCharsets.US_ASCII));
        out.write(separatorLine('-').getBytes(StandardCharsets.US_ASCII));

        // 5. Line Items Rows
        for (BillItem item : bill.getItems()) {
            String name = item.getProduct().getName();
            if (name.length() > 18) {
                name = name.substring(0, 16) + "..";
            }
            String qty = String.valueOf(item.getQuantity());
            String price = String.format("%.2f", item.getUnitPrice());
            String total = String.format("%.2f", item.getLineTotal());

            out.write(formatColumns(name, qty, price, total).getBytes(StandardCharsets.US_ASCII));
        }
        out.write(separatorLine('-').getBytes(StandardCharsets.US_ASCII));

        // 6. Summary Totals (Right Aligned Values)
        out.write(formatSummaryRow("Subtotal:", String.format("Rs. %.2f", bill.getSubtotal())).getBytes(StandardCharsets.US_ASCII));
        out.write(formatSummaryRow("Tax (GST):", String.format("Rs. %.2f", bill.getTotalTax())).getBytes(StandardCharsets.US_ASCII));
        if (bill.getTotalDiscount() > 0) {
            out.write(formatSummaryRow("Discount Savings:", String.format("-Rs. %.2f", bill.getTotalDiscount())).getBytes(StandardCharsets.US_ASCII));
        }

        out.write(separatorLine('=').getBytes(StandardCharsets.US_ASCII));
        out.write(CMD_BOLD_ON);
        out.write(formatSummaryRow("GRAND TOTAL:", String.format("Rs. %.2f", bill.getGrandTotal())).getBytes(StandardCharsets.US_ASCII));
        out.write(CMD_BOLD_OFF);
        out.write(separatorLine('=').getBytes(StandardCharsets.US_ASCII));

        // 7. Payment Info
        out.write(("Payment Mode   : " + bill.getPaymentMode() + "\n").getBytes(StandardCharsets.US_ASCII));
        if (bill.getTransactionId() != null && !bill.getTransactionId().isEmpty()) {
            out.write(("Transaction Ref: " + bill.getTransactionId() + "\n").getBytes(StandardCharsets.US_ASCII));
        }
        out.write(feedLines(1));

        // 8. Code128 Thermal Barcode Generation
        out.write(CMD_ALIGN_CENTER);
        out.write(generateCode128Barcode(bill.getBillId()));
        out.write(feedLines(1));

        // 9. Footer Text
        out.write(("*** THANK YOU FOR SHOPPING WITH US! ***\n").getBytes(StandardCharsets.US_ASCII));
        out.write(("Please retain this invoice for any exchange/returns.\n").getBytes(StandardCharsets.US_ASCII));
        out.write(("Items once sold can be returned within 48 hours.\n").getBytes(StandardCharsets.US_ASCII));

        // 10. Feed & Cut
        out.write(feedLines(4));
        out.write(CMD_PAPER_CUT);

        return out.toByteArray();
    }

    /**
     * Generates ESC/POS Code128 Barcode Commands.
     */
    public byte[] generateCode128Barcode(String data) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();

        // 1. Set barcode height to 60 dots
        b.write(new byte[]{0x1D, 0x68, 0x3C});

        // 2. Set barcode width to 2
        b.write(new byte[]{0x1D, 0x77, 0x02});

        // 3. Print HRI characters below barcode
        b.write(new byte[]{0x1D, 0x48, 0x02});

        // 4. GS k Code128 command (Format B: 0x1D, 0x6B, 0x49, length, data)
        byte[] raw = data.getBytes(StandardCharsets.US_ASCII);
        b.write(new byte[]{0x1D, 0x6B, 0x49, (byte) raw.length});
        b.write(raw);

        return b.toByteArray();
    }

    public byte[] feedLines(int n) {
        return new byte[]{0x1B, 0x64, (byte) Math.max(1, n)};
    }

    private String separatorLine(char ch) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < LINE_WIDTH; i++) {
            sb.append(ch);
        }
        sb.append("\n");
        return sb.toString();
    }

    private String formatColumns(String c1, String c2, String c3, String c4) {
        return String.format("%-18s %3s %8s %9s\n", c1, c2, c3, c4);
    }

    private String formatSummaryRow(String label, String value) {
        int pad = LINE_WIDTH - label.length() - value.length();
        StringBuilder sb = new StringBuilder(label);
        for (int i = 0; i < Math.max(1, pad); i++) {
            sb.append(' ');
        }
        sb.append(value).append("\n");
        return sb.toString();
    }

    /**
     * Formats raw bytes into an annotated hexadecimal and ASCII dump
     * for visual inspection and debugging.
     */
    public String toFormattedHexDump(byte[] data) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("ESC/POS STREAM DUMP (%d bytes total)\n", data.length));
        sb.append("Offset   Hex Bytes                                         ASCII Preview\n");
        sb.append("------------------------------------------------------------------------\n");

        for (int i = 0; i < data.length; i += 16) {
            sb.append(String.format("%06X:  ", i));

            // Hex Bytes
            for (int j = 0; j < 16; j++) {
                if (i + j < data.length) {
                    sb.append(String.format("%02X ", data[i + j]));
                } else {
                    sb.append("   ");
                }
                if (j == 7) sb.append(" ");
            }
            sb.append(" ");

            // ASCII Preview
            for (int j = 0; j < 16; j++) {
                if (i + j < data.length) {
                    byte b = data[i + j];
                    if (b >= 32 && b <= 126) {
                        sb.append((char) b);
                    } else if (b == 0x1B) {
                        sb.append("<ESC>");
                    } else if (b == 0x1D) {
                        sb.append("<GS>");
                    } else {
                        sb.append('.');
                    }
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    /**
     * Exports raw ESC/POS binary bytes to disk (.bin or .escpos).
     */
    public void exportToFile(byte[] data, File file) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(data);
            fos.flush();
        }
    }
}
