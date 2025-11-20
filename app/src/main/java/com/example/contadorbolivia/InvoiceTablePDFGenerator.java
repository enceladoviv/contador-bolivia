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
import java.util.List;
import java.util.Locale;

/**
 * Generador de PDF para tabla de facturas
 */
public class InvoiceTablePDFGenerator {

    private static final int PAGE_WIDTH = 595;  // A4
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 30;
    private static final int ROW_HEIGHT = 25;
    private static final int HEADER_HEIGHT = 30;

    private Context context;
    private PdfDocument pdfDocument;
    private PdfDocument.Page currentPage;
    private Canvas canvas;
    private int yPosition;
    private int pageNumber = 1;

    public InvoiceTablePDFGenerator(Context context) {
        this.context = context;
    }

    public String generateInvoiceTable(List<InvoiceDatabase.Invoice> invoices) {
        try {
            pdfDocument = new PdfDocument();
            startNewPage();

            // Header del documento
            drawDocumentHeader();
            yPosition += 20;

            // Header de la tabla
            drawTableHeader();
            yPosition += HEADER_HEIGHT;

            // Datos
            int rowNumber = 1;
            double total = 0;

            for (InvoiceDatabase.Invoice invoice : invoices) {
                // Si no cabe en la página, crear nueva
                if (yPosition + ROW_HEIGHT > PAGE_HEIGHT - MARGIN - 50) {
                    finishPage();
                    startNewPage();
                    drawTableHeader();
                    yPosition += HEADER_HEIGHT;
                }

                drawInvoiceRow(invoice, rowNumber);
                yPosition += ROW_HEIGHT;
                rowNumber++;
                total += invoice.amount;
            }

            // Total
            yPosition += 10;
            drawTotalRow(total, invoices.size());

            // Footer
            drawFooter();

            finishPage();

            // Guardar
            return savePDF();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Error al generar PDF: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private void startNewPage() {
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(
                PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create();
        currentPage = pdfDocument.startPage(pageInfo);
        canvas = currentPage.getCanvas();
        yPosition = MARGIN;

        if (pageNumber > 1) {
            drawPageNumber();
        }
        pageNumber++;
    }

    private void finishPage() {
        pdfDocument.finishPage(currentPage);
    }

    private void drawDocumentHeader() {
        Paint paint = new Paint();

        // Título
        paint.setColor(Color.rgb(25, 118, 210));
        paint.setTextSize(22);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("TABLA DE FACTURAS SCRAPEADAS", MARGIN, yPosition, paint);
        yPosition += 25;

        // Fecha de generación
        paint.setColor(Color.BLACK);
        paint.setTextSize(10);
        paint.setTypeface(Typeface.DEFAULT);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("es", "BO"));
        canvas.drawText("Generado: " + sdf.format(new Date()), MARGIN, yPosition, paint);
        yPosition += 15;

        // Línea separadora
        paint.setColor(Color.LTGRAY);
        paint.setStrokeWidth(2);
        canvas.drawLine(MARGIN, yPosition, PAGE_WIDTH - MARGIN, yPosition, paint);
        yPosition += 5;
    }

    private void drawTableHeader() {
        Paint paint = new Paint();

        // Fondo del header
        paint.setColor(Color.rgb(200, 230, 255));
        canvas.drawRect(MARGIN, yPosition, PAGE_WIDTH - MARGIN,
                yPosition + HEADER_HEIGHT, paint);

        // Bordes
        paint.setColor(Color.BLACK);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        canvas.drawRect(MARGIN, yPosition, PAGE_WIDTH - MARGIN,
                yPosition + HEADER_HEIGHT, paint);

        // Texto del header
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(9);

        int col1 = MARGIN + 5;
        int col2 = MARGIN + 35;
        int col3 = MARGIN + 180;
        int col4 = MARGIN + 280;
        int col5 = MARGIN + 370;

        canvas.drawText("#", col1, yPosition + 18, paint);
        canvas.drawText("Número", col2, yPosition + 18, paint);
        canvas.drawText("Fecha", col3, yPosition + 18, paint);
        canvas.drawText("Moneda", col4, yPosition + 18, paint);
        canvas.drawText("Monto", col5, yPosition + 18, paint);
    }

    private void drawInvoiceRow(InvoiceDatabase.Invoice invoice, int rowNumber) {
        Paint paint = new Paint();

        // Fondo alternado
        if (rowNumber % 2 == 0) {
            paint.setColor(Color.rgb(245, 245, 245));
            canvas.drawRect(MARGIN, yPosition, PAGE_WIDTH - MARGIN,
                    yPosition + ROW_HEIGHT, paint);
        }

        // Bordes
        paint.setColor(Color.LTGRAY);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(0.5f);
        canvas.drawRect(MARGIN, yPosition, PAGE_WIDTH - MARGIN,
                yPosition + ROW_HEIGHT, paint);

        // Texto
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.BLACK);
        paint.setTextSize(8);
        paint.setTypeface(Typeface.DEFAULT);

        int col1 = MARGIN + 5;
        int col2 = MARGIN + 35;
        int col3 = MARGIN + 180;
        int col4 = MARGIN + 280;
        int col5 = MARGIN + 370;

        // Número de fila
        canvas.drawText(String.valueOf(rowNumber), col1, yPosition + 15, paint);

        // Número de factura
        String invoiceNum = invoice.invoiceNumber != null ?
                invoice.invoiceNumber : "ID-" + invoice.id;
        if (invoiceNum.length() > 20) {
            invoiceNum = invoiceNum.substring(0, 17) + "...";
        }
        canvas.drawText(invoiceNum, col2, yPosition + 15, paint);

        // Fecha
        String date = invoice.date != null ? invoice.date :
                invoice.scrapedDate.substring(0, 10);
        canvas.drawText(date, col3, yPosition + 15, paint);

        // Moneda
        canvas.drawText(invoice.currency, col4, yPosition + 15, paint);

        // Monto (alineado a la derecha)
        String amountStr = String.format("%.2f", invoice.amount);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(amountStr, col5, yPosition + 15, paint);
    }

    private void drawTotalRow(double total, int count) {
        Paint paint = new Paint();

        // Fondo
        paint.setColor(Color.rgb(232, 245, 233));
        canvas.drawRect(MARGIN, yPosition, PAGE_WIDTH - MARGIN,
                yPosition + ROW_HEIGHT + 5, paint);

        // Bordes
        paint.setColor(Color.BLACK);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        canvas.drawRect(MARGIN, yPosition, PAGE_WIDTH - MARGIN,
                yPosition + ROW_HEIGHT + 5, paint);

        // Texto
        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(11);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        canvas.drawText("TOTAL (" + count + " facturas):",
                MARGIN + 35, yPosition + 18, paint);

        String totalStr = String.format("Bs. %.2f", total);
        canvas.drawText(totalStr, MARGIN + 370, yPosition + 18, paint);
    }

    private void drawFooter() {
        Paint paint = new Paint();
        paint.setColor(Color.GRAY);
        paint.setTextSize(8);
        paint.setTextAlign(Paint.Align.CENTER);

        int footerY = PAGE_HEIGHT - 20;

        canvas.drawText("Contador Bolivia App - Tabla de Facturas",
                PAGE_WIDTH / 2, footerY, paint);
    }

    private void drawPageNumber() {
        Paint paint = new Paint();
        paint.setColor(Color.GRAY);
        paint.setTextSize(9);
        paint.setTextAlign(Paint.Align.RIGHT);

        canvas.drawText("Página " + (pageNumber - 1),
                PAGE_WIDTH - MARGIN, MARGIN - 10, paint);
    }

    private String savePDF() {
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOCUMENTS), "ContadorBolivia");

            if (!dir.exists()) {
                dir.mkdirs();
            }

            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
            String filename = "Tabla_Facturas_" + sdf.format(new Date()) + ".pdf";
            File file = new File(dir, filename);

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
}