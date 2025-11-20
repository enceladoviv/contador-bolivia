package com.example.contadorbolivia;


import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Generador de reportes PDF para cálculos tributarios
 */
public class PDFReportGenerator {

    private static final int PAGE_WIDTH = 595;  // A4 width in points
    private static final int PAGE_HEIGHT = 842; // A4 height in points
    private static final int MARGIN = 40;
    private static final int LINE_HEIGHT = 20;

    private Context context;
    private PdfDocument pdfDocument;
    private PdfDocument.Page currentPage;
    private Canvas canvas;
    private int yPosition;

    public PDFReportGenerator(Context context) {
        this.context = context;
    }

    /**
     * Genera un reporte de RC-IVA en PDF
     */
    public String generateRCIVAReport(double salarioBruto, int dependientes,
                                      double impuestoAnual, double impuestoMensual,
                                      double tipoCambio, double ufv) {
        try {
            pdfDocument = new PdfDocument();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(
                    PAGE_WIDTH, PAGE_HEIGHT, 1).create();
            currentPage = pdfDocument.startPage(pageInfo);
            canvas = currentPage.getCanvas();
            yPosition = MARGIN;

            // Header
            drawHeader("REPORTE RC-IVA");
            drawLine();
            yPosition += 10;

            // Información general
            drawSubtitle("Información General");
            drawText("Fecha de emisión: " + getCurrentDate());
            drawText("Tipo de cambio: Bs. " + String.format("%.2f", tipoCambio));
            drawText("UFV: " + String.format("%.5f", ufv));
            yPosition += 10;

            // Datos del cálculo
            drawSubtitle("Datos del Cálculo");
            drawText("Salario Bruto Mensual: Bs. " + formatCurrency(salarioBruto));
            drawText("Salario Bruto Anual: Bs. " + formatCurrency(salarioBruto * 12));
            drawText("Número de Dependientes: " + dependientes);
            yPosition += 10;

            // Deducciones
            drawSubtitle("Deducciones");
            double minimoNoImponible = 2 * 24500;
            double deduccionDependientes = dependientes * 13000;
            drawText("Mínimo No Imponible (2 SMN): Bs. " + formatCurrency(minimoNoImponible));
            drawText("Deducción por Dependientes: Bs. " + formatCurrency(deduccionDependientes));
            double totalDeducciones = minimoNoImponible + deduccionDependientes;
            drawText("Total Deducciones: Bs. " + formatCurrency(totalDeducciones), true);
            yPosition += 10;

            // Base imponible
            drawSubtitle("Base Imponible");
            double baseImponible = Math.max(0, (salarioBruto * 12) - totalDeducciones);
            drawText("Base Imponible Anual: Bs. " + formatCurrency(baseImponible), true);
            yPosition += 10;

            // Escala progresiva
            drawSubtitle("Escala Progresiva Aplicada");
            drawText("• De 0 a 50,000: 0%");
            drawText("• De 50,001 a 60,000: 5%");
            drawText("• De 60,001 a 80,000: 10%");
            drawText("• De 80,001 a 120,000: 15%");
            drawText("• De 120,001 en adelante: 20%");
            yPosition += 10;

            // Resultado
            drawSubtitle("Resultado Final");
            drawText("Impuesto Anual: Bs. " + formatCurrency(impuestoAnual), true);
            drawText("Impuesto Mensual: Bs. " + formatCurrency(impuestoMensual), true);
            drawText("Salario Líquido Mensual: Bs. " +
                    formatCurrency(salarioBruto - impuestoMensual), true);

            // Footer
            drawFooter();

            pdfDocument.finishPage(currentPage);

            // Guardar archivo
            String filename = savePDF("RC_IVA_" + getCurrentTimestamp());
            return filename;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Genera un reporte de IUE en PDF
     */
    public String generateIUEReport(double utilidadNeta, double iue,
                                    double tipoCambio, double ufv) {
        try {
            pdfDocument = new PdfDocument();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(
                    PAGE_WIDTH, PAGE_HEIGHT, 1).create();
            currentPage = pdfDocument.startPage(pageInfo);
            canvas = currentPage.getCanvas();
            yPosition = MARGIN;

            // Header
            drawHeader("REPORTE IUE");
            drawLine();
            yPosition += 10;

            // Información general
            drawSubtitle("Información General");
            drawText("Fecha de emisión: " + getCurrentDate());
            drawText("Tipo de cambio: Bs. " + String.format("%.2f", tipoCambio));
            drawText("UFV: " + String.format("%.5f", ufv));
            yPosition += 10;

            // Cálculo
            drawSubtitle("Impuesto sobre Utilidades de Empresas");
            drawText("Utilidad Neta: Bs. " + formatCurrency(utilidadNeta));
            drawText("Alícuota aplicada: 25%");
            yPosition += 10;

            drawSubtitle("Resultado");
            drawText("IUE a Pagar: Bs. " + formatCurrency(iue), true);
            drawText("Utilidad después de IUE: Bs. " +
                    formatCurrency(utilidadNeta - iue), true);

            // Notas
            yPosition += 20;
            drawSubtitle("Notas Importantes");
            drawSmallText("• El IUE debe pagarse dentro de los 120 días posteriores");
            drawSmallText("  al cierre de la gestión fiscal.");
            drawSmallText("• Presentar declaración jurada F-500 en el SIN.");

            drawFooter();
            pdfDocument.finishPage(currentPage);

            String filename = savePDF("IUE_" + getCurrentTimestamp());
            return filename;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Genera un reporte de IT en PDF
     */
    public String generateITReport(double ingresosBrutos, double it,
                                   double tipoCambio, double ufv) {
        try {
            pdfDocument = new PdfDocument();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(
                    PAGE_WIDTH, PAGE_HEIGHT, 1).create();
            currentPage = pdfDocument.startPage(pageInfo);
            canvas = currentPage.getCanvas();
            yPosition = MARGIN;

            // Header
            drawHeader("REPORTE IT");
            drawLine();
            yPosition += 10;

            // Información general
            drawSubtitle("Información General");
            drawText("Fecha de emisión: " + getCurrentDate());
            drawText("Tipo de cambio: Bs. " + String.format("%.2f", tipoCambio));
            drawText("UFV: " + String.format("%.5f", ufv));
            yPosition += 10;

            // Cálculo
            drawSubtitle("Impuesto a las Transacciones");
            drawText("Ingresos Brutos: Bs. " + formatCurrency(ingresosBrutos));
            drawText("Alícuota aplicada: 3%");
            yPosition += 10;

            drawSubtitle("Resultado");
            drawText("IT a Pagar: Bs. " + formatCurrency(it), true);
            drawText("Ingresos Netos: Bs. " +
                    formatCurrency(ingresosBrutos - it), true);

            // Notas
            yPosition += 20;
            drawSubtitle("Notas Importantes");
            drawSmallText("• El IT es deducible del IUE como pago a cuenta.");
            drawSmallText("• Pago mensual dentro de los primeros 10 días del mes siguiente.");
            drawSmallText("• Presentar formulario F-200 en el SIN.");

            drawFooter();
            pdfDocument.finishPage(currentPage);

            String filename = savePDF("IT_" + getCurrentTimestamp());
            return filename;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Métodos de dibujo

    private void drawHeader(String title) {
        Paint paint = new Paint();
        paint.setColor(Color.rgb(25, 118, 210)); // Primary color
        paint.setTextSize(24);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(title, MARGIN, yPosition, paint);
        yPosition += 30;
    }

    private void drawSubtitle(String subtitle) {
        Paint paint = new Paint();
        paint.setColor(Color.BLACK);
        paint.setTextSize(14);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(subtitle, MARGIN, yPosition, paint);
        yPosition += LINE_HEIGHT;
    }

    private void drawText(String text) {
        drawText(text, false);
    }

    private void drawText(String text, boolean bold) {
        Paint paint = new Paint();
        paint.setColor(Color.BLACK);
        paint.setTextSize(12);
        if (bold) {
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        }
        canvas.drawText(text, MARGIN + 10, yPosition, paint);
        yPosition += LINE_HEIGHT;
    }

    private void drawSmallText(String text) {
        Paint paint = new Paint();
        paint.setColor(Color.DKGRAY);
        paint.setTextSize(10);
        canvas.drawText(text, MARGIN + 10, yPosition, paint);
        yPosition += 15;
    }

    private void drawLine() {
        Paint paint = new Paint();
        paint.setColor(Color.LTGRAY);
        paint.setStrokeWidth(2);
        canvas.drawLine(MARGIN, yPosition, PAGE_WIDTH - MARGIN, yPosition, paint);
        yPosition += 10;
    }

    private void drawFooter() {
        Paint paint = new Paint();
        paint.setColor(Color.GRAY);
        paint.setTextSize(9);
        paint.setTextAlign(Paint.Align.CENTER);

        String footer = "Documento generado por Contador Bolivia App";
        canvas.drawText(footer, PAGE_WIDTH / 2, PAGE_HEIGHT - 40, paint);

        String disclaimer = "Este reporte es informativo. Consulte con un contador certificado.";
        canvas.drawText(disclaimer, PAGE_WIDTH / 2, PAGE_HEIGHT - 25, paint);
    }

    // Métodos auxiliares

    private String savePDF(String filename) {
        try {
            // Directorio de Documentos
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOCUMENTS), "ContadorBolivia");

            if (!dir.exists()) {
                dir.mkdirs();
            }

            File file = new File(dir, filename + ".pdf");
            FileOutputStream fos = new FileOutputStream(file);
            pdfDocument.writeTo(fos);
            pdfDocument.close();
            fos.close();

            Toast.makeText(context, "PDF guardado en: " + file.getAbsolutePath(),
                    Toast.LENGTH_LONG).show();

            return file.getAbsolutePath();

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(context, "Error al guardar PDF: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private String formatCurrency(double amount) {
        return String.format("%,.2f", amount);
    }

    private String getCurrentDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", new Locale("es", "BO"));
        return sdf.format(new Date());
    }

    private String getCurrentTimestamp() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        return sdf.format(new Date());
    }
}