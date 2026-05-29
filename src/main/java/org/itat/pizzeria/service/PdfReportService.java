package org.itat.pizzeria.service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;

import org.itat.pizzeria.model.PizzaOrder;
import org.springframework.stereotype.Service;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BarcodeQRCode;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

@Service
public class PdfReportService {

    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, BaseColor.BLACK);
    private static final Font SECTION_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, BaseColor.BLACK);
    private static final Font BODY_FONT = FontFactory.getFont(FontFactory.HELVETICA, 10, BaseColor.DARK_GRAY);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PizzaOrderService pizzaOrderService;

    public PdfReportService(PizzaOrderService pizzaOrderService) {
        if (pizzaOrderService == null) {
            throw new IllegalArgumentException("El servicio de pedidos no puede ser nulo.");
        }
        this.pizzaOrderService = pizzaOrderService;
    }

    public byte[] buildDailyReport(String pizzaMixChartImage, String dailyRevenueChartImage) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36, 36, 40, 36);
            PdfWriter.getInstance(document, output);
            document.open();

            List<PizzaOrder> orders = pizzaOrderService.getTodayConfirmedOrders();
            int totalSales = orders.stream().mapToInt(pizzaOrderService::calculateTotal).sum();

            addTitle(document, "Reporte diario de ventas y pedidos");
            document.add(new Paragraph("Fecha: " + LocalDate.now().format(DATE_FORMAT), BODY_FONT));
            document.add(new Paragraph("Pedidos confirmados: " + orders.size(), BODY_FONT));
            document.add(new Paragraph("Ventas totales: $" + totalSales + " MXN", BODY_FONT));
            addSpace(document);

            addSection(document, "Graficas");
            addChartImage(document, pizzaMixChartImage, "Tipos de pizza vendidos en el dia");
            addChartImage(document, dailyRevenueChartImage, "Ganancias por dia");

            addSection(document, "Detalle de pedidos confirmados");
            document.add(buildOrdersTable(orders));
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new PdfGenerationException("No fue posible generar el reporte diario.", exception);
        }
    }

    public byte[] buildTicket(PizzaOrder order) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document document = new Document(new Rectangle(260, 520), 20, 20, 24, 24);
            PdfWriter.getInstance(document, output);
            document.open();

            addTitle(document, "Ticket Pizzeria ITAT");
            document.add(centered("Pedido: " + order.getId(), BODY_FONT));
            document.add(centered("Fecha: " + order.getPaidAt().format(DATE_TIME_FORMAT), BODY_FONT));
            addSpace(document);

            document.add(new Paragraph("Cliente: " + order.getCustomerName(), BODY_FONT));
            document.add(new Paragraph("Telefono: " + order.getPhone(), BODY_FONT));
            document.add(new Paragraph("Entrega: " + order.getDeliveryAddress(), BODY_FONT));
            addSpace(document);
            document.add(new Paragraph("Producto: " + order.getPizzaType(), BODY_FONT));
            document.add(new Paragraph("Cantidad: " + order.getQuantity(), BODY_FONT));
            document.add(new Paragraph("Precio unitario: $" + pizzaOrderService.getUnitPrice(order.getPizzaType()) + " MXN",
                    BODY_FONT));
            document.add(new Paragraph("Total pagado: $" + pizzaOrderService.calculateTotal(order) + " MXN", SECTION_FONT));
            addSpace(document);

            BarcodeQRCode qrCode = new BarcodeQRCode(order.getId(), 150, 150, null);
            Image qrImage = qrCode.getImage();
            qrImage.setAlignment(Element.ALIGN_CENTER);
            document.add(qrImage);
            document.add(centered("QR con ID del pedido", BODY_FONT));

            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new PdfGenerationException("No fue posible generar el ticket del pedido.", exception);
        }
    }

    private void addTitle(Document document, String title) throws Exception {
        Paragraph paragraph = new Paragraph(title, TITLE_FONT);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        paragraph.setSpacingAfter(12);
        document.add(paragraph);
    }

    private void addSection(Document document, String title) throws Exception {
        Paragraph paragraph = new Paragraph(title, SECTION_FONT);
        paragraph.setSpacingBefore(8);
        paragraph.setSpacingAfter(8);
        document.add(paragraph);
    }

    private void addChartImage(Document document, String chartImage, String title) throws Exception {
        if (chartImage == null || chartImage.isBlank()) {
            document.add(new Paragraph(title + ": grafica no disponible.", BODY_FONT));
            return;
        }

        document.add(new Paragraph(title, BODY_FONT));
        Image image = Image.getInstance(decodeDataUrl(chartImage));
        image.setAlignment(Element.ALIGN_CENTER);
        image.scaleToFit(470, 210);
        image.setSpacingAfter(12);
        document.add(image);
    }

    private PdfPTable buildOrdersTable(List<PizzaOrder> orders) {
        PdfPTable table = new PdfPTable(new float[] { 2.4f, 2.3f, 1f, 1.4f });
        table.setWidthPercentage(100);
        addHeader(table, "Cliente");
        addHeader(table, "Pizza");
        addHeader(table, "Cant.");
        addHeader(table, "Total");

        for (PizzaOrder order : orders) {
            addCell(table, order.getCustomerName());
            addCell(table, order.getPizzaType());
            addCell(table, String.valueOf(order.getQuantity()));
            addCell(table, "$" + pizzaOrderService.calculateTotal(order));
        }

        if (orders.isEmpty()) {
            PdfPCell emptyCell = new PdfPCell(new Phrase("No hay pedidos confirmados para el dia.", BODY_FONT));
            emptyCell.setColspan(4);
            emptyCell.setPadding(8);
            table.addCell(emptyCell);
        }

        return table;
    }

    private void addHeader(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10)));
        cell.setBackgroundColor(new BaseColor(241, 181, 59));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, BODY_FONT));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private Paragraph centered(String text, Font font) {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        return paragraph;
    }

    private void addSpace(Document document) throws Exception {
        document.add(new Paragraph(" ", BODY_FONT));
    }

    private byte[] decodeDataUrl(String dataUrl) {
        String base64 = dataUrl.contains(",") ? dataUrl.substring(dataUrl.indexOf(',') + 1) : dataUrl;
        return Base64.getDecoder().decode(base64);
    }

    private static class PdfGenerationException extends RuntimeException {

        private PdfGenerationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
