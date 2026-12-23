package pe.elfogon.web.service;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.stereotype.Service;
import pe.elfogon.web.model.*;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Genera el PDF de una boleta o factura usando los datos del restaurante
 * ({@link Configuracion}), el comprobante emitido y el pedido.
 */
@Service
public class BoletaPdfService {

    private static final DeviceRgb COLOR_BRASA = new DeviceRgb(179, 74, 44);
    private static final DeviceRgb COLOR_TINTA = new DeviceRgb(42, 33, 24);
    private static final DeviceRgb COLOR_ARENA = new DeviceRgb(243, 236, 220);
    private static final DeviceRgb COLOR_BLANCO = new DeviceRgb(255, 255, 255);
    private static final DeviceRgb COLOR_GRIS = new DeviceRgb(110, 110, 110);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public byte[] generar(Comprobante comprobante, Pedido pedido, Configuracion config, Pago pago) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document doc = new Document(pdf, PageSize.A4);
            doc.setMargins(38, 38, 38, 38);

            PdfFont bold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont normal = PdfFontFactory.createFont(StandardFonts.HELVETICA);

            String moneda = (config.getSimboloMoneda() != null && !config.getSimboloMoneda().isBlank())
                    ? config.getSimboloMoneda() + " " : "S/ ";
            String titulo = comprobante.getTipo() == TipoComprobante.FACTURA ? "FACTURA" : "BOLETA DE VENTA";

            // ===== ENCABEZADO =====
            Table header = new Table(UnitValue.createPercentArray(new float[]{58, 42})).useAllAvailableWidth();

            Cell restaurante = new Cell().setBorder(Border.NO_BORDER).setPadding(0);
            restaurante.add(new Paragraph(nvl(config.getNombreComercial(), "Restaurante"))
                    .setFont(bold).setFontSize(17).setFontColor(COLOR_BRASA).setMarginBottom(2));
            if (config.getRazonSocial() != null && !config.getRazonSocial().isBlank()) {
                restaurante.add(new Paragraph(config.getRazonSocial()).setFont(normal).setFontSize(9).setFontColor(COLOR_TINTA).setMarginBottom(1));
            }
            if (config.getDireccion() != null && !config.getDireccion().isBlank()) {
                restaurante.add(new Paragraph(config.getDireccion()).setFont(normal).setFontSize(9).setFontColor(COLOR_GRIS).setMarginBottom(1));
            }
            StringBuilder contacto = new StringBuilder();
            if (config.getTelefono() != null && !config.getTelefono().isBlank()) contacto.append("Tel: ").append(config.getTelefono());
            if (config.getCorreo() != null && !config.getCorreo().isBlank()) {
                if (contacto.length() > 0) contacto.append("  ·  ");
                contacto.append(config.getCorreo());
            }
            if (contacto.length() > 0) {
                restaurante.add(new Paragraph(contacto.toString()).setFont(normal).setFontSize(8.5f).setFontColor(COLOR_GRIS).setMarginBottom(1));
            }
            restaurante.add(new Paragraph("RUC: " + nvl(config.getRuc(), "-")).setFont(bold).setFontSize(9).setFontColor(COLOR_TINTA));
            header.addCell(restaurante);

            Cell cajaComprobante = new Cell().setBorder(new SolidBorder(COLOR_BRASA, 1))
                    .setBackgroundColor(COLOR_ARENA).setPadding(10)
                    .setTextAlignment(TextAlignment.CENTER).setVerticalAlignment(com.itextpdf.layout.properties.VerticalAlignment.MIDDLE);
            cajaComprobante.add(new Paragraph("R.U.C. " + nvl(config.getRuc(), "-")).setFont(normal).setFontSize(8.5f).setFontColor(COLOR_GRIS));
            cajaComprobante.add(new Paragraph(titulo).setFont(bold).setFontSize(13).setFontColor(COLOR_BRASA).setMarginTop(2).setMarginBottom(2));
            cajaComprobante.add(new Paragraph("N° " + comprobante.getNumeroFormateado()).setFont(bold).setFontSize(12).setFontColor(COLOR_TINTA));
            cajaComprobante.add(new Paragraph("Fecha: " + comprobante.getFechaEmision().format(FMT)).setFont(normal).setFontSize(8.5f).setFontColor(COLOR_GRIS).setMarginTop(3));
            header.addCell(cajaComprobante);
            doc.add(header);

            doc.add(new Paragraph("\u00A0").setFont(normal).setFontSize(3).setMarginTop(2).setMarginBottom(4)
                    .setBorderBottom(new SolidBorder(COLOR_BRASA, 1.5f)));

            // ===== DATOS DEL CLIENTE =====
            Table cliente = new Table(UnitValue.createPercentArray(new float[]{18, 82})).useAllAvailableWidth().setMarginBottom(10);
            addDato(cliente, "Cliente:", comprobante.getNombreCliente(), bold, normal);
            addDato(cliente, comprobante.getTipoDoc() + ":", comprobante.getNumDoc(), bold, normal);
            if (comprobante.getDireccion() != null) addDato(cliente, "Dirección:", comprobante.getDireccion(), bold, normal);
            if (comprobante.getCorreo() != null) addDato(cliente, "Correo:", comprobante.getCorreo(), bold, normal);
            if (comprobante.getTelefono() != null) addDato(cliente, "Teléfono:", comprobante.getTelefono(), bold, normal);
            addDato(cliente, "Pedido:", "#" + pedido.getId() + " · Código " + pedido.getCodigo(), bold, normal);
            addDato(cliente, "Modalidad:", pedido.getModalidad().getEtiqueta()
                    + (pedido.getMesa() != null ? " (" + pedido.getMesa().getEtiqueta() + ")" : ""), bold, normal);
            if (pedido.getDireccion() != null) addDato(cliente, "Dirección entrega:", pedido.getDireccion(), bold, normal);
            doc.add(cliente);

            // ===== TABLA DE DETALLE =====
            Table tabla = new Table(UnitValue.createPercentArray(new float[]{7, 43, 12, 18, 20})).useAllAvailableWidth();
            String[] cabeceras = {"#", "Descripción", "Cant.", "P. Unit.", "Importe"};
            TextAlignment[] alineaciones = {TextAlignment.LEFT, TextAlignment.LEFT, TextAlignment.CENTER, TextAlignment.RIGHT, TextAlignment.RIGHT};
            for (int i = 0; i < cabeceras.length; i++) {
                tabla.addHeaderCell(new Cell()
                        .add(new Paragraph(cabeceras[i]).setFont(bold).setFontSize(9).setFontColor(ColorConstants.WHITE))
                        .setBackgroundColor(COLOR_TINTA).setTextAlignment(alineaciones[i]).setPadding(6));
            }

            List<DetallePedido> detalles = pedido.getDetalles();
            for (int i = 0; i < detalles.size(); i++) {
                DetallePedido d = detalles.get(i);
                DeviceRgb fondo = (i % 2 == 0) ? COLOR_BLANCO : COLOR_ARENA;
                String nombrePlato = nvl(d.getPlato().getNombre(), "Plato") + (d.getNota() != null ? " (" + d.getNota() + ")" : "");
                tabla.addCell(celda(String.valueOf(i + 1), normal, TextAlignment.LEFT, fondo));
                tabla.addCell(celda(nombrePlato, normal, TextAlignment.LEFT, fondo));
                tabla.addCell(celda(String.valueOf(d.getCantidad()), normal, TextAlignment.CENTER, fondo));
                tabla.addCell(celda(moneda + d.getPrecioUnitario().setScale(2, RoundingMode.HALF_UP).toPlainString(), normal, TextAlignment.RIGHT, fondo));
                tabla.addCell(celda(moneda + d.getSubtotalLinea().setScale(2, RoundingMode.HALF_UP).toPlainString(), normal, TextAlignment.RIGHT, fondo));
            }
            doc.add(tabla);

            // ===== TOTALES =====
            Table totales = new Table(UnitValue.createPercentArray(new float[]{65, 22, 13})).useAllAvailableWidth().setMarginTop(8);
            addTotal(totales, "Subtotal:", moneda + fmt(comprobante.getSubtotal()), normal, COLOR_TINTA);
            if (mayorCero(comprobante.getDescuento())) {
                addTotal(totales, "Descuento" + (pedido.getCupon() != null ? " (cupón " + pedido.getCupon().getCodigo() + ")" : "") + ":",
                        "- " + moneda + fmt(comprobante.getDescuento()), normal, new DeviceRgb(200, 40, 55));
            }
            if (mayorCero(comprobante.getEnvio())) {
                addTotal(totales, "Envío:", moneda + fmt(comprobante.getEnvio()), normal, COLOR_TINTA);
            }
            totales.addCell(new Cell().setBorder(Border.NO_BORDER));
            totales.addCell(new Cell().setBorder(Border.NO_BORDER)
                    .add(new Paragraph("TOTAL:").setFont(bold).setFontSize(12).setFontColor(COLOR_BRASA))
                    .setTextAlignment(TextAlignment.RIGHT).setPadding(4));
            totales.addCell(new Cell().setBorder(new SolidBorder(COLOR_BRASA, 1))
                    .add(new Paragraph(moneda + fmt(comprobante.getTotal())).setFont(bold).setFontSize(12).setFontColor(COLOR_BRASA))
                    .setTextAlignment(TextAlignment.RIGHT).setPadding(4).setBackgroundColor(COLOR_ARENA));
            if (mayorCero(comprobante.getImpuesto())) {
                addTotal(totales, "IGV incluido (" + fmt(config.getIgv()) + "%):", moneda + fmt(comprobante.getImpuesto()), normal, COLOR_GRIS);
            }
            if (pago != null && mayorCero(pago.getPropina())) {
                addTotal(totales, "Propina:", moneda + fmt(pago.getPropina()), normal, COLOR_TINTA);
            }
            doc.add(totales);

            // ===== PAGO =====
            doc.add(new Paragraph("\u00A0").setFont(normal).setFontSize(3).setMarginTop(8).setMarginBottom(2)
                    .setBorderBottom(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.8f)));
            if (pago != null) {
                StringBuilder pagoTxt = new StringBuilder("PAGADO · ").append(pago.getMetodo().getEtiqueta());
                if (pago.getFecha() != null) pagoTxt.append(" · ").append(pago.getFecha().format(FMT));
                if (pago.getReferencia() != null) pagoTxt.append(" · Ref: ").append(pago.getReferencia());
                doc.add(new Paragraph(pagoTxt.toString()).setFont(bold).setFontSize(9).setFontColor(new DeviceRgb(25, 135, 84)));
                if (pago.getMetodo() == MetodoPago.EFECTIVO && pago.getMontoRecibido() != null) {
                    doc.add(new Paragraph("Recibido: " + moneda + fmt(pago.getMontoRecibido())
                            + "   ·   Vuelto: " + moneda + fmt(pago.getVuelto()))
                            .setFont(normal).setFontSize(9).setFontColor(COLOR_TINTA));
                }
            } else {
                doc.add(new Paragraph("PENDIENTE DE PAGO").setFont(bold).setFontSize(9).setFontColor(COLOR_BRASA));
            }

            if (pedido.getCupon() != null) {
                doc.add(new Paragraph("Cupón aplicado: " + pedido.getCupon().getCodigo())
                        .setFont(normal).setFontSize(8.5f).setFontColor(COLOR_GRIS).setMarginTop(2));
            }

            // ===== PIE =====
            doc.add(new Paragraph("\u00A0").setFont(normal).setFontSize(3).setMarginTop(12).setMarginBottom(4)
                    .setBorderBottom(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.8f)));
            if (config.getMensajePie() != null && !config.getMensajePie().isBlank()) {
                doc.add(new Paragraph(config.getMensajePie()).setFont(bold).setFontSize(11)
                        .setFontColor(COLOR_BRASA).setTextAlignment(TextAlignment.CENTER));
            }
            doc.add(new Paragraph("Documento generado por " + nvl(config.getNombreComercial(), "el restaurante")
                    + " · Representación impresa del comprobante de venta.")
                    .setFont(normal).setFontSize(8).setFontColor(COLOR_GRIS).setTextAlignment(TextAlignment.CENTER));

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Error al generar el PDF: " + e.getMessage(), e);
        }
    }

    private void addDato(Table t, String label, String valor, PdfFont bold, PdfFont normal) {
        t.addCell(new Cell().setBorder(Border.NO_BORDER).setPadding(2)
                .add(new Paragraph(label).setFont(bold).setFontSize(9).setFontColor(COLOR_TINTA)));
        t.addCell(new Cell().setBorder(Border.NO_BORDER).setPadding(2)
                .add(new Paragraph(nvl(valor, "-")).setFont(normal).setFontSize(9).setFontColor(COLOR_TINTA)));
    }

    private Cell celda(String texto, PdfFont font, TextAlignment align, DeviceRgb fondo) {
        return new Cell().add(new Paragraph(texto).setFont(font).setFontSize(9))
                .setTextAlignment(align).setPadding(5).setBackgroundColor(fondo)
                .setBorder(Border.NO_BORDER).setBorderBottom(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.5f));
    }

    private void addTotal(Table t, String label, String valor, PdfFont font, DeviceRgb color) {
        t.addCell(new Cell().setBorder(Border.NO_BORDER));
        t.addCell(new Cell().setBorder(Border.NO_BORDER)
                .add(new Paragraph(label).setFont(font).setFontSize(9.5f).setFontColor(color))
                .setTextAlignment(TextAlignment.RIGHT).setPadding(3));
        t.addCell(new Cell().setBorder(Border.NO_BORDER)
                .add(new Paragraph(valor).setFont(font).setFontSize(9.5f).setFontColor(color))
                .setTextAlignment(TextAlignment.RIGHT).setPadding(3));
    }

    private String fmt(BigDecimal v) {
        return (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private boolean mayorCero(BigDecimal v) {
        return v != null && v.compareTo(BigDecimal.ZERO) > 0;
    }

    private String nvl(String s, String defecto) {
        return s == null || s.isBlank() ? defecto : s;
    }
}
