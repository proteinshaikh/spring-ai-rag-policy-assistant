package com.zeeshan.policy;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

/**
 * Draws a statement as a PDF.
 */
final class StatementPdf {

    private static final Color NAVY = new Color(0x0F2540);
    private static final Color LIGHT_BLUE = new Color(0x81C7D4);
    private static final Color LINE = new Color(0xD9E0E9);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private StatementPdf() {
    }

    static byte[] write(DemoBank.Account account, DateRange range, BigDecimal opening, List<DemoBank.Transaction> items) {
        var out = new ByteArrayOutputStream();
        var document = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(document, out);
        document.open();

        document.add(new Paragraph("Komorebi Bank", font(20, Font.BOLD, NAVY)));
        document.add(new Paragraph("Account statement", font(11, Font.BOLD, NAVY)));
        var closing = items.isEmpty() ? opening : items.getLast().balance();
        var about = new Paragraph(16, String.join("\n",
                DemoBank.CUSTOMER,
                account.title + " ending " + account.number.substring(account.number.length() - 4),
                "Period: " + DAY.format(range.from()) + " to " + DAY.format(range.to()),
                "Opening balance: " + BankingDesk.money(opening),
                "Closing balance: " + BankingDesk.money(closing)), font(10, Font.NORMAL, Color.BLACK));
        about.setSpacingBefore(14);
        about.setSpacingAfter(14);
        document.add(about);

        var table = new PdfPTable(new float[]{17, 43, 20, 20});
        table.setWidthPercentage(100);
        table.setHeaderRows(1); // repeated on every page
        for (var title : List.of("Date", "Description", "Amount (AED)", "Balance (AED)")) {
            var cell = cell(title, font(9, Font.BOLD, LIGHT_BLUE), title.contains("AED"));
            cell.setBackgroundColor(NAVY);
            table.addCell(cell);
        }
        var normal = font(9, Font.NORMAL, Color.BLACK);
        for (var t : items) {
            table.addCell(cell(DAY.format(t.date()), normal, false));
            table.addCell(cell(t.description(), normal, false));
            table.addCell(cell(String.format(Locale.ENGLISH, "%,.2f", t.amount()), normal, true));
            table.addCell(cell(String.format(Locale.ENGLISH, "%,.2f", t.balance()), normal, true));
        }
        document.add(table);
        if (items.isEmpty()) {
            document.add(new Paragraph("No transactions in this period.", normal));
        }
        // Keep this line: a statement without it could be passed off as a real one.
        var note = new Paragraph("Sample statement from a fictional bank.", font(8, Font.NORMAL, Color.GRAY));
        note.setSpacingBefore(12);
        document.add(note);
        document.close();
        return out.toByteArray();
    }

    private static PdfPCell cell(String text, Font font, boolean right) {
        var cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(right ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(LINE);
        cell.setPadding(6);
        return cell;
    }

    private static Font font(float size, int style, Color color) {
        return FontFactory.getFont(FontFactory.HELVETICA, size, style, color);
    }
}
