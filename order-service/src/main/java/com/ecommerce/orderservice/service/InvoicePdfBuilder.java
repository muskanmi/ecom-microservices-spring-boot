package com.ecommerce.orderservice.service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderItem;
import com.ecommerce.orderservice.entity.ShippingAddress;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

/** Draws a simple tax-invoice style PDF for an order. */
public final class InvoicePdfBuilder {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private InvoicePdfBuilder() {
    }

    public static byte[] build(Order order) {
        Document document = new Document(PageSize.A4, 40, 40, 40, 40);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);

            document.add(new Paragraph("INVOICE", title));
            document.add(new Paragraph("SmartCart Marketplace", normal));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Invoice for order " + order.getOrderNumber(), bold));
            if (order.getCreatedAt() != null) {
                document.add(new Paragraph("Order date: " + order.getCreatedAt().format(DATE), normal));
            }
            document.add(new Paragraph("Payment status: " + order.getPaymentStatus(), normal));
            document.add(new Paragraph(" "));

            ShippingAddress a = order.getShippingAddress();
            if (a != null) {
                document.add(new Paragraph("Ship to", bold));
                document.add(new Paragraph(join(a.getFullName(), a.getPhone()), normal));
                document.add(new Paragraph(join(a.getAddressLine1(), a.getAddressLine2()), normal));
                document.add(new Paragraph(join(a.getCity(), a.getState(), a.getPincode(), a.getCountry()), normal));
                document.add(new Paragraph(" "));
            }

            PdfPTable table = new PdfPTable(new float[] { 5, 1.2f, 2, 2 });
            table.setWidthPercentage(100);
            header(table, "Item", bold, Element.ALIGN_LEFT);
            header(table, "Qty", bold, Element.ALIGN_RIGHT);
            header(table, "Price", bold, Element.ALIGN_RIGHT);
            header(table, "Total", bold, Element.ALIGN_RIGHT);

            for (OrderItem item : order.getItems()) {
                cell(table, item.getProductName(), normal, Element.ALIGN_LEFT);
                cell(table, String.valueOf(item.getQuantity()), normal, Element.ALIGN_RIGHT);
                cell(table, money(item.getPrice()), normal, Element.ALIGN_RIGHT);
                cell(table, money(item.getTotalPrice()), normal, Element.ALIGN_RIGHT);
            }
            document.add(table);
            document.add(new Paragraph(" "));

            PdfPTable totals = new PdfPTable(new float[] { 7, 3 });
            totals.setWidthPercentage(50);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            row(totals, "Subtotal", money(order.getSubtotal()), normal);
            if (order.getDiscount() != null && order.getDiscount().signum() > 0) {
                row(totals, "Discount" + (order.getCouponCode() != null ? " (" + order.getCouponCode() + ")" : ""),
                        "- " + money(order.getDiscount()), normal);
            }
            row(totals, "Shipping", money(order.getShippingFee()), normal);
            row(totals, "Total", money(order.getTotalAmount()), bold);
            document.add(totals);

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Thank you for shopping with us.", normal));
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return out.toByteArray();
    }

    static String money(BigDecimal value) {
        BigDecimal v = value == null ? BigDecimal.ZERO : value;
        return String.format(Locale.ENGLISH, "Rs. %,.2f", v);
    }

    private static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(part.trim());
            }
        }
        return sb.toString();
    }

    private static void header(PdfPTable table, String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(align);
        cell.setBackgroundColor(new java.awt.Color(238, 240, 234));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private static void cell(PdfPTable table, String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, font));
        cell.setHorizontalAlignment(align);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private static void row(PdfPTable table, String label, String value, Font font) {
        PdfPCell l = new PdfPCell(new Phrase(label, font));
        l.setBorder(0);
        PdfPCell r = new PdfPCell(new Phrase(value, font));
        r.setBorder(0);
        r.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(l);
        table.addCell(r);
    }
}
