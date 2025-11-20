package com.example.contadorbolivia;


import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextView tvTipoCambio, tvUFV, tvFecha, tvResultado;
    private EditText etMontoBase, etDependientes;
    private Button btnActualizar, btnCalcularRCIVA, btnCalcularIUE, btnCalcularIT, btnExportarPDF, btnFacturas;
    private ProgressBar progressBar;
    private ScrollView scrollResultados;
    private String tipoCalculoActual = "";
    private double ultimoResultado = 0;

    private double tipoCambioCompra = 6.96;
    private double tipoCambioVenta = 6.96;
    private double ufvActual = 2.55;
    private ExecutorService executor;
    private Handler mainHandler;
    private DecimalFormat df = new DecimalFormat("#,##0.00");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        // Solicitar permisos de almacenamiento
        if (!PermissionsHelper.hasStoragePermission(this)) {
            PermissionsHelper.requestStoragePermission(this);
        }

        // Cargar datos iniciales
        actualizarDatos();

        btnActualizar.setOnClickListener(v -> actualizarDatos());
        btnCalcularRCIVA.setOnClickListener(v -> calcularRCIVA());
        btnCalcularIUE.setOnClickListener(v -> calcularIUE());
        btnCalcularIT.setOnClickListener(v -> calcularIT());
        btnExportarPDF.setOnClickListener(v -> exportarAPDF());
        btnFacturas.setOnClickListener(v -> abrirFacturas());
    }

    private void abrirFacturas() {
        Intent intent = new Intent(this, InvoiceActivity.class);
        startActivity(intent);
    }

    private void initializeViews() {
        tvTipoCambio = findViewById(R.id.tvTipoCambio);
        tvUFV = findViewById(R.id.tvUFV);
        tvFecha = findViewById(R.id.tvFecha);
        tvResultado = findViewById(R.id.tvResultado);
        etMontoBase = findViewById(R.id.etMontoBase);
        etDependientes = findViewById(R.id.etDependientes);
        btnActualizar = findViewById(R.id.btnActualizar);
        btnCalcularRCIVA = findViewById(R.id.btnCalcularRCIVA);
        btnCalcularIUE = findViewById(R.id.btnCalcularIUE);
        btnCalcularIT = findViewById(R.id.btnCalcularIT);
        btnExportarPDF = findViewById(R.id.btnExportarPDF);
        btnFacturas = findViewById(R.id.btnFacturas);
        progressBar = findViewById(R.id.progressBar);
        scrollResultados = findViewById(R.id.scrollResultados);

        // Fecha actual
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", new Locale("es", "BO"));
        tvFecha.setText("Fecha: " + sdf.format(new Date()));

        // Botón exportar PDF inicialmente oculto
        btnExportarPDF.setVisibility(View.GONE);
    }

    private void actualizarDatos() {
        progressBar.setVisibility(View.VISIBLE);
        btnActualizar.setEnabled(false);

        executor.execute(() -> {
            try {
                // Scraping Tipo de Cambio BCB
                scrapeTipoCambio();

                // Scraping UFV
                scrapeUFV();

                mainHandler.post(() -> {
                    tvTipoCambio.setText(String.format("TC: Bs. %.2f (C) / Bs. %.2f (V)",
                            tipoCambioCompra, tipoCambioVenta));
                    tvUFV.setText(String.format("UFV: %.5f", ufvActual));
                    progressBar.setVisibility(View.GONE);
                    btnActualizar.setEnabled(true);
                    Toast.makeText(MainActivity.this, "Datos actualizados", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnActualizar.setEnabled(true);
                    Toast.makeText(MainActivity.this,
                            "Error al actualizar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void scrapeTipoCambio() throws Exception {
        // Simulación de scraping del BCB
        // En producción, usar: Document doc = Jsoup.connect("https://www.bcb.gob.bo").get();
        // Por ahora usamos valores de ejemplo
        tipoCambioCompra = 6.96;
        tipoCambioVenta = 6.96;

        /* Ejemplo real de scraping:
        Document doc = Jsoup.connect("https://www.bcb.gob.bo")
            .userAgent("Mozilla/5.0")
            .timeout(10000)
            .get();

        Elements tcElements = doc.select(".tipo-cambio");
        if (!tcElements.isEmpty()) {
            tipoCambioCompra = Double.parseDouble(tcElements.get(0).text().replaceAll("[^0-9.]", ""));
            tipoCambioVenta = Double.parseDouble(tcElements.get(1).text().replaceAll("[^0-9.]", ""));
        }
        */
    }

    private void scrapeUFV() throws Exception {
        // Simulación de scraping de UFV
        ufvActual = 2.55287;

        /* Ejemplo real de scraping:
        Document doc = Jsoup.connect("https://www.bcb.gob.bo/librerias/indicadores/ufv/gestion.php")
            .userAgent("Mozilla/5.0")
            .timeout(10000)
            .get();

        Element ufvElement = doc.selectFirst(".valor-ufv");
        if (ufvElement != null) {
            ufvActual = Double.parseDouble(ufvElement.text().replaceAll("[^0-9.]", ""));
        }
        */
    }

    private void calcularRCIVA() {
        String montoStr = etMontoBase.getText().toString();
        String depStr = etDependientes.getText().toString();

        if (montoStr.isEmpty()) {
            Toast.makeText(this, "Ingrese el salario bruto mensual", Toast.LENGTH_SHORT).show();
            return;
        }

        double salarioBruto = Double.parseDouble(montoStr);
        int dependientes = depStr.isEmpty() ? 0 : Integer.parseInt(depStr);

        // Cálculo RC-IVA según normativa boliviana 2024
        double minimoNoImponible = 2 * 24500; // 2 SMN en UFVs
        double deduccionDependientes = dependientes * 13000; // Bs por dependiente

        double baseImponible = salarioBruto * 12; // Anual
        baseImponible -= minimoNoImponible;
        baseImponible -= deduccionDependientes;

        double impuesto = 0;
        String detalle = "=== CÁLCULO RC-IVA ===\n\n";
        detalle += "Salario Bruto Mensual: Bs. " + df.format(salarioBruto) + "\n";
        detalle += "Salario Bruto Anual: Bs. " + df.format(salarioBruto * 12) + "\n";
        detalle += "Mínimo No Imponible: Bs. " + df.format(minimoNoImponible) + "\n";
        detalle += "Deducción Dependientes: Bs. " + df.format(deduccionDependientes) + "\n";
        detalle += "Base Imponible: Bs. " + df.format(Math.max(0, baseImponible)) + "\n\n";

        if (baseImponible > 0) {
            // Escala progresiva
            if (baseImponible <= 50000) {
                impuesto = 0;
            } else if (baseImponible <= 60000) {
                impuesto = (baseImponible - 50000) * 0.05;
            } else if (baseImponible <= 80000) {
                impuesto = 500 + (baseImponible - 60000) * 0.10;
            } else if (baseImponible <= 120000) {
                impuesto = 2500 + (baseImponible - 80000) * 0.15;
            } else {
                impuesto = 8500 + (baseImponible - 120000) * 0.20;
            }

            detalle += "Escala Aplicada:\n";
            detalle += "• 0 - 50,000: 0%\n";
            detalle += "• 50,001 - 60,000: 5%\n";
            detalle += "• 60,001 - 80,000: 10%\n";
            detalle += "• 80,001 - 120,000: 15%\n";
            detalle += "• 120,001+: 20%\n\n";
        }

        double impuestoMensual = impuesto / 12;

        detalle += "IMPUESTO ANUAL: Bs. " + df.format(impuesto) + "\n";
        detalle += "IMPUESTO MENSUAL: Bs. " + df.format(impuestoMensual) + "\n";
        detalle += "SALARIO LÍQUIDO: Bs. " + df.format(salarioBruto - impuestoMensual);

        tvResultado.setText(detalle);
        scrollResultados.setVisibility(View.VISIBLE);
        btnExportarPDF.setVisibility(View.VISIBLE);
        tipoCalculoActual = "RC-IVA";
        ultimoResultado = impuesto;
    }

    private void exportarAPDF() {
        if (tipoCalculoActual.isEmpty()) {
            Toast.makeText(this, "Primero realice un cálculo", Toast.LENGTH_SHORT).show();
            return;
        }

        PDFReportGenerator pdfGenerator = new PDFReportGenerator(this);
        String filename = null;

        try {
            String montoStr = etMontoBase.getText().toString();
            if (montoStr.isEmpty()) return;

            double monto = Double.parseDouble(montoStr);

            switch (tipoCalculoActual) {
                case "RC-IVA":
                    String depStr = etDependientes.getText().toString();
                    int dependientes = depStr.isEmpty() ? 0 : Integer.parseInt(depStr);
                    double impuestoMensual = ultimoResultado / 12;
                    filename = pdfGenerator.generateRCIVAReport(
                            monto, dependientes, ultimoResultado, impuestoMensual,
                            tipoCambioCompra, ufvActual);
                    break;

                case "IUE":
                    double iue = monto * 0.25;
                    filename = pdfGenerator.generateIUEReport(
                            monto, iue, tipoCambioCompra, ufvActual);
                    break;

                case "IT":
                    double it = monto * 0.03;
                    filename = pdfGenerator.generateITReport(
                            monto, it, tipoCambioCompra, ufvActual);
                    break;
            }

            if (filename != null) {
                Toast.makeText(this, "✅ PDF generado correctamente", Toast.LENGTH_LONG).show();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error al generar PDF: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void calcularIUE() {
        String montoStr = etMontoBase.getText().toString();

        if (montoStr.isEmpty()) {
            Toast.makeText(this, "Ingrese la utilidad neta", Toast.LENGTH_SHORT).show();
            return;
        }

        double utilidadNeta = Double.parseDouble(montoStr);

        // IUE = 25% sobre utilidad neta
        double iue = utilidadNeta * 0.25;

        String detalle = "=== CÁLCULO IUE ===\n\n";
        detalle += "Impuesto sobre las Utilidades de las Empresas\n\n";
        detalle += "Utilidad Neta: Bs. " + df.format(utilidadNeta) + "\n";
        detalle += "Alícuota: 25%\n\n";
        detalle += "IUE A PAGAR: Bs. " + df.format(iue) + "\n";
        detalle += "Utilidad después de IUE: Bs. " + df.format(utilidadNeta - iue);

        tvResultado.setText(detalle);
        scrollResultados.setVisibility(View.VISIBLE);
        btnExportarPDF.setVisibility(View.VISIBLE);
        tipoCalculoActual = "IUE";
    }

    private void calcularIT() {
        String montoStr = etMontoBase.getText().toString();

        if (montoStr.isEmpty()) {
            Toast.makeText(this, "Ingrese los ingresos brutos", Toast.LENGTH_SHORT).show();
            return;
        }

        double ingresosBrutos = Double.parseDouble(montoStr);

        // IT = 3% sobre ingresos brutos
        double it = ingresosBrutos * 0.03;

        String detalle = "=== CÁLCULO IT ===\n\n";
        detalle += "Impuesto a las Transacciones\n\n";
        detalle += "Ingresos Brutos: Bs. " + df.format(ingresosBrutos) + "\n";
        detalle += "Alícuota: 3%\n\n";
        detalle += "IT A PAGAR: Bs. " + df.format(it) + "\n";
        detalle += "Ingresos Netos: Bs. " + df.format(ingresosBrutos - it) + "\n\n";
        detalle += "Nota: El IT es deducible del IUE";

        tvResultado.setText(detalle);
        scrollResultados.setVisibility(View.VISIBLE);
        btnExportarPDF.setVisibility(View.VISIBLE);
        tipoCalculoActual = "IT";
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (PermissionsHelper.checkPermissionResult(requestCode, grantResults)) {
            Toast.makeText(this, "Permisos concedidos", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Se necesitan permisos para exportar PDF",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
}