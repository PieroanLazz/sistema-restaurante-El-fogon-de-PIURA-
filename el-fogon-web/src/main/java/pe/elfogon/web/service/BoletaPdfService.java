package pe.elfogon.web.service;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.font.PdfFont;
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
import com.itextpdf.io.font.constants.StandardFonts;
import org.springframework.stereotype.Service;
import pe.elfogon.web.model.ComprobanteDatos;
import pe.elfogon.web.model.DetallePedido;
import pe.elfogon.web.model.Pedido;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Genera boletas y facturas en formato PDF usando iText 7.
 */
@Service
public class BoletaPdfService {

    private static final DeviceRgb COLOR_BRASA = new DeviceRgb(179, 74, 44);
    private static final DeviceRgb COLOR_TINTA = new DeviceRgb(42, 33, 24);
    private static final DeviceRgb COLOR_ARENA = new DeviceRgb(243, 236, 220);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /**
     * Genera un PDF de boleta o factura para el pedido dado usando datos del cliente por defecto.
     */
    public byte[] generar(Pedido pedido) {
        ComprobanteDatos datos = new ComprobanteDatos();
        datos.setTipoComprobante(pedido.getTipoComprobante());
        datos.setNombreCompleto(pedido.getCliente().getNombre());
        datos.setCorreo(pedido.getCliente().getCorreo());
        datos.setTelefono(pedido.getCliente().getTelefono());
        datos.setDireccion(pedido.getDireccion());
        datos.setTipoDocIdentidad("DNI");
        datos.setNumDocIdentidad("—");
        return generar(pedido, datos);
    }

    /**
     * Genera un PDF de boleta o factura con datos personalizados/validados de facturación.
     */
    public byte[] generar(Pedido pedido, ComprobanteDatos datos) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document doc = new Document(pdf, PageSize.A4);
            doc.setMargins(40, 40, 40, 40);

            PdfFont fontBold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont fontNormal = PdfFontFactory.createFont(StandardFonts.HELVETICA);

            String tipoDoc = (datos != null && datos.getTipoComprobante() != null && !datos.getTipoComprobante().isBlank())
                    ? datos.getTipoComprobante().toUpperCase()
                    : pedido.getTipoComprobante();

            // ===== ENCABEZADO =====
            Table header = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                    .useAllAvailableWidth();

            // Columna izquierda: datos del restaurante
            Cell restaurante = new Cell().setBorder(Border.NO_BORDER);
            restaurante.add(new Paragraph("EL FOGÓN DE PIURA")
                    .setFont(fontBold).setFontSize(18).setFontColor(COLOR_BRASA));
            restaurante.add(new Paragraph("Restaurante de comida piurana")
                    .setFont(fontNormal).setFontSize(10).setFontColor(COLOR_TINTA));
            restaurante.add(new Paragraph("Av. Grau 456, Piura · Tel: 073-123456")
                    .setFont(fontNormal).setFontSize(9).setFontColor(ColorConstants.GRAY));
            restaurante.add(new Paragraph("RUC: 20123456789")
                    .setFont(fontNormal).setFontSize(9).setFontColor(ColorConstants.GRAY));
            header.addCell(restaurante);

            // Columna derecha: tipo de comprobante
            Cell comprobante = new Cell().setBorder(Border.NO_BORDER)
                    .setTextAlignment(TextAlignment.RIGHT);
            comprobante.add(new Paragraph(tipoDoc + " ELECTRÓNICA")
                    .setFont(fontBold).setFontSize(14).setFontColor(COLOR_BRASA));
            comprobante.add(new Paragraph("N° " + (tipoDoc.equals("FACTURA") ? "F001-" : "B001-") + String.format("%06d", pedido.getId()))
                    .setFont(fontBold).setFontSize(12).setFontColor(COLOR_TINTA));
            comprobante.add(new Paragraph("Fecha: " + pedido.getFecha().format(FMT))
                    .setFont(fontNormal).setFontSize(10));
            header.addCell(comprobante);

            doc.add(header);

            // Línea separadora
            doc.add(new Paragraph("").setBorderBottom(new SolidBorder(COLOR_BRASA, 2)).setMarginBottom(10));

            // ===== DATOS DEL CLIENTE / RECEPTOR =====
            Table datosCliente = new Table(UnitValue.createPercentArray(new float[]{30, 70}))
                    .useAllAvailableWidth().setMarginBottom(15);

            String nombreFinal = (datos != null && datos.getNombreCompleto() != null && !datos.getNombreCompleto().isBlank())
                    ? datos.getNombreCompleto() : pedido.getCliente().getNombre();
            String docTipo = (datos != null && datos.getTipoDocIdentidad() != null) ? datos.getTipoDocIdentidad() : "DNI";
            String docNum = (datos != null && datos.getNumDocIdentidad() != null && !datos.getNumDocIdentidad().isBlank())
                    ? datos.getNumDocIdentidad() : "—";
            String dirFinal = (datos != null && datos.getDireccion() != null && !datos.getDireccion().isBlank())
                    ? datos.getDireccion() : pedido.getDireccion();
            String correoFinal = (datos != null && datos.getCorreo() != null && !datos.getCorreo().isBlank())
                    ? datos.getCorreo() : pedido.getCliente().getCorreo();
            String telFinal = (datos != null && datos.getTelefono() != null && !datos.getTelefono().isBlank())
                    ? datos.getTelefono() : pedido.getCliente().getTelefono();

            addDatoFila(datosCliente, "Cliente / Razón Social:", nombreFinal, fontBold, fontNormal);
            addDatoFila(datosCliente, docTipo + ":", docNum, fontBold, fontNormal);
            addDatoFila(datosCliente, "Correo:", correoFinal, fontBold, fontNormal);
            if (telFinal != null && !telFinal.isBlank()) {
                addDatoFila(datosCliente, "Teléfono:", telFinal, fontBold, fontNormal);
            }
            addDatoFila(datosCliente, "Modalidad:", pedido.getModalidad().getEtiqueta(), fontBold, fontNormal);
            if (dirFinal != null && !dirFinal.isBlank()) {
                addDatoFila(datosCliente, "Dirección:", dirFinal, fontBold, fontNormal);
            }
            addDatoFila(datosCliente, "Estado:", pedido.getEstado().getEtiqueta(), fontBold, fontNormal);

            doc.add(datosCliente);

            // ===== TABLA DE DETALLE =====
            Table tabla = new Table(UnitValue.createPercentArray(new float[]{8, 42, 15, 15, 20}))
                    .useAllAvailableWidth();

            // Cabecera
            String[] cabeceras = {"#", "Plato", "Cant.", "P. Unit.", "Subtotal"};
            for (String cab : cabeceras) {
                tabla.addHeaderCell(new Cell()
                        .add(new Paragraph(cab).setFont(fontBold).setFontSize(10).setFontColor(ColorConstants.WHITE))
                        .setBackgroundColor(COLOR_TINTA)
                        .setTextAlignment(cab.equals("#") || cab.equals("Plato") ? TextAlignment.LEFT : TextAlignment.RIGHT)
                        .setPadding(6));
            }

            // Filas de detalle
            List<DetallePedido> detalles = pedido.getDetalles();
            for (int i = 0; i < detalles.size(); i++) {
                DetallePedido d = detalles.get(i);
                DeviceRgb bg = (i % 2 == 0) ? ColorConstants.WHITE instanceof DeviceRgb ? (DeviceRgb)ColorConstants.WHITE : new DeviceRgb(255,255,255) : COLOR_ARENA;

                tabla.addCell(celda(String.valueOf(i + 1), fontNormal, TextAlignment.LEFT).setBackgroundColor(bg));
                tabla.addCell(celda(d.getPlato().getNombre(), fontNormal, TextAlignment.LEFT).setBackgroundColor(bg));
                tabla.addCell(celda(String.valueOf(d.getCantidad()), fontNormal, TextAlignment.RIGHT).setBackgroundColor(bg));
                tabla.addCell(celda("S/ " + d.getPrecioUnitario().toPlainString(), fontNormal, TextAlignment.RIGHT).setBackgroundColor(bg));
                tabla.addCell(celda("S/ " + d.getSubtotalLinea().toPlainString(), fontNormal, TextAlignment.RIGHT).setBackgroundColor(bg));
            }

            doc.add(tabla);

            // ===== TOTALES =====
            Table totales = new Table(UnitValue.createPercentArray(new float[]{65, 15, 20}))
                    .useAllAvailableWidth().setMarginTop(10);

            addTotalFila(totales, "Subtotal:", pedido.getSubtotal(), fontNormal, fontNormal);
            if (pedido.getEnvio().compareTo(BigDecimal.ZERO) > 0) {
                addTotalFila(totales, "Envío:", pedido.getEnvio(), fontNormal, fontNormal);
            }
            if (pedido.getDescuento().compareTo(BigDecimal.ZERO) > 0) {
                addTotalFilaDescuento(totales, "Descuento (cupón " +
                        (pedido.getCupon() != null ? pedido.getCupon().getCodigo() : "") + "):",
                        pedido.getDescuento(), fontNormal);
            }

            // Fila TOTAL con estilo resaltado
            totales.addCell(new Cell().setBorder(Border.NO_BORDER));
            totales.addCell(new Cell().setBorder(Border.NO_BORDER)
                    .add(new Paragraph("TOTAL:").setFont(fontBold).setFontSize(12).setFontColor(COLOR_BRASA))
                    .setTextAlignment(TextAlignment.RIGHT).setPadding(4));
            totales.addCell(new Cell().setBorder(Border.NO_BORDER)
                    .add(new Paragraph("S/ " + pedido.getTotal().toPlainString()).setFont(fontBold).setFontSize(12).setFontColor(COLOR_BRASA))
                    .setTextAlignment(TextAlignment.RIGHT).setPadding(4)
                    .setBorderTop(new SolidBorder(COLOR_BRASA, 2)));

            doc.add(totales);

            // ===== PIE =====
            doc.add(new Paragraph("").setBorderBottom(new SolidBorder(ColorConstants.LIGHT_GRAY, 1)).setMarginTop(30));
            doc.add(new Paragraph("¡Gracias por su preferencia!")
                    .setFont(fontBold).setFontSize(11).setFontColor(COLOR_BRASA)
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(10));
            doc.add(new Paragraph("El Fogón de Piura · Documento generado electrónicamente")
                    .setFont(fontNormal).setFontSize(8).setFontColor(ColorConstants.GRAY)
                    .setTextAlignment(TextAlignment.CENTER));

            doc.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Error al generar el PDF: " + e.getMessage(), e);
        }
    }

    // ---- Helpers ----
    private Cell celda(String texto, PdfFont font, TextAlignment align) {
        return new Cell().add(new Paragraph(texto).setFont(font).setFontSize(9))
                .setTextAlignment(align).setPadding(5).setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.5f));
    }

    private void addDatoFila(Table t, String label, String valor, PdfFont bold, PdfFont normal) {
        t.addCell(new Cell().add(new Paragraph(label).setFont(bold).setFontSize(10))
                .setBorder(Border.NO_BORDER).setPadding(3));
        t.addCell(new Cell().add(new Paragraph(valor).setFont(normal).setFontSize(10))
                .setBorder(Border.NO_BORDER).setPadding(3));
    }

    private void addTotalFila(Table t, String label, BigDecimal valor, PdfFont boldFont, PdfFont normalFont) {
        t.addCell(new Cell().setBorder(Border.NO_BORDER));
        t.addCell(new Cell().setBorder(Border.NO_BORDER)
                .add(new Paragraph(label).setFont(normalFont).setFontSize(10))
                .setTextAlignment(TextAlignment.RIGHT).setPadding(3));
        t.addCell(new Cell().setBorder(Border.NO_BORDER)
                .add(new Paragraph("S/ " + valor.toPlainString()).setFont(normalFont).setFontSize(10))
                .setTextAlignment(TextAlignment.RIGHT).setPadding(3));
    }

    private void addTotalFilaDescuento(Table t, String label, BigDecimal valor, PdfFont normalFont) {
        t.addCell(new Cell().setBorder(Border.NO_BORDER));
        t.addCell(new Cell().setBorder(Border.NO_BORDER)
                .add(new Paragraph(label).setFont(normalFont).setFontSize(10).setFontColor(new DeviceRgb(220, 53, 69)))
                .setTextAlignment(TextAlignment.RIGHT).setPadding(3));
        t.addCell(new Cell().setBorder(Border.NO_BORDER)
                .add(new Paragraph("- S/ " + valor.toPlainString()).setFont(normalFont).setFontSize(10).setFontColor(new DeviceRgb(220, 53, 69)))
                .setTextAlignment(TextAlignment.RIGHT).setPadding(3));
    }
}

