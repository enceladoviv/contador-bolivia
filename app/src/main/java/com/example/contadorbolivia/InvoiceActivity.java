package com.example.contadorbolivia;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class InvoiceActivity extends AppCompatActivity {

    private EditText etUrl;
    private Button btnScrape, btnExportTable, btnClearAll, btnViewStats, btnGenerarDemo;
    private ProgressBar progressBar;
    private TextView tvStatus, tvStats;
    private RecyclerView recyclerView;
    private InvoiceAdapter adapter;

    private InvoiceDatabase database;
    private ExecutorService executor;
    private Handler mainHandler;
    private List<InvoiceDatabase.Invoice> invoiceList;

    //demo


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_invoice);

        // Configurar ActionBar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("📄 Scraping de Facturas");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        initializeViews();

        database = new InvoiceDatabase(this);
        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
        invoiceList = new ArrayList<>();

        setupRecyclerView();
        loadInvoices();

        btnScrape.setOnClickListener(v -> scrapeInvoice());
        btnExportTable.setOnClickListener(v -> exportTableToPDF());
        btnClearAll.setOnClickListener(v -> showClearConfirmation());
        btnViewStats.setOnClickListener(v -> showStatistics());
        btnGenerarDemo.setOnClickListener(v -> cargarFacturasDemo());

    }

    private void initializeViews() {
        etUrl = findViewById(R.id.etUrl);
        btnScrape = findViewById(R.id.btnScrape);
        btnExportTable = findViewById(R.id.btnExportTable);
        btnClearAll = findViewById(R.id.btnClearAll);
        btnViewStats = findViewById(R.id.btnViewStats);
        btnGenerarDemo = findViewById(R.id.btnGenerarDemo);
        progressBar = findViewById(R.id.progressBar);
        tvStatus = findViewById(R.id.tvStatus);
        tvStats = findViewById(R.id.tvStats);
        recyclerView = findViewById(R.id.recyclerView);
    }

    private void setupRecyclerView() {
        adapter = new InvoiceAdapter(invoiceList, new InvoiceAdapter.OnInvoiceClickListener() {
            @Override
            public void onDeleteClick(int position) {
                deleteInvoice(position);
            }

            @Override
            public void onEditClick(int position) {
                editInvoice(position);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void scrapeInvoice() {
        String url = etUrl.getText().toString().trim();

        if (url.isEmpty()) {
            Toast.makeText(this, "Ingrese una URL", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!url.startsWith("http")) {
            url = "https://" + url;
            etUrl.setText(url);
        }

        progressBar.setVisibility(View.VISIBLE);
        btnScrape.setEnabled(false);
        tvStatus.setText("Scrapeando factura...");
        tvStatus.setVisibility(View.VISIBLE);

        String finalUrl = url;
        executor.execute(() -> {
            try {
                InvoiceScraper.InvoiceData invoiceData = InvoiceScraper.scrapeInvoice(finalUrl);

                if (invoiceData.amount > 0) {
                    long id = database.insertInvoiceData(invoiceData);

                    mainHandler.post(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnScrape.setEnabled(true);
                        tvStatus.setText(String.format("✅ Factura scrapeada: %s %.2f",
                                invoiceData.currency, invoiceData.amount));
                        etUrl.setText("");
                        loadInvoices();

                        Toast.makeText(InvoiceActivity.this,
                                "Factura guardada con ID: " + id, Toast.LENGTH_SHORT).show();
                    });
                } else {
                    mainHandler.post(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnScrape.setEnabled(true);
                        tvStatus.setText("⚠️ No se encontró monto en la página");
                        showDebugDialog(finalUrl);
                    });
                }

            } catch (Exception e) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnScrape.setEnabled(true);
                    tvStatus.setText("❌ Error: " + e.getMessage());
                    Toast.makeText(InvoiceActivity.this,
                            "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void loadInvoices() {
        executor.execute(() -> {
            List<InvoiceDatabase.Invoice> invoices = database.getAllInvoices();

            mainHandler.post(() -> {
                invoiceList.clear();
                invoiceList.addAll(invoices);
                adapter.notifyDataSetChanged();

                updateStats();

                if (invoiceList.isEmpty()) {
                    tvStatus.setText("No hay facturas guardadas");
                    tvStatus.setVisibility(View.VISIBLE);
                } else {
                    tvStatus.setVisibility(View.GONE);
                }
            });
        });
    }

    private void updateStats() {
        double total = 0;
        for (InvoiceDatabase.Invoice invoice : invoiceList) {
            total += invoice.amount;
        }

        tvStats.setText(String.format("Total: %d facturas | Suma: Bs. %.2f",
                invoiceList.size(), total));
    }

    private void deleteInvoice(int position) {
        InvoiceDatabase.Invoice invoice = invoiceList.get(position);

        new AlertDialog.Builder(this)
                .setTitle("Eliminar Factura")
                .setMessage("¿Está seguro de eliminar esta factura?")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    executor.execute(() -> {
                        database.deleteInvoice(invoice.id);
                        mainHandler.post(this::loadInvoices);
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void editInvoice(int position) {
        InvoiceDatabase.Invoice invoice = invoiceList.get(position);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Editar Factura");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_invoice, null);
        EditText etAmount = dialogView.findViewById(R.id.etAmount);
        EditText etNotes = dialogView.findViewById(R.id.etNotes);

        etAmount.setText(String.valueOf(invoice.amount));
        etNotes.setText(invoice.notes);

        builder.setView(dialogView);
        builder.setPositiveButton("Guardar", (dialog, which) -> {
            try {
                invoice.amount = Double.parseDouble(etAmount.getText().toString());
                invoice.notes = etNotes.getText().toString();

                executor.execute(() -> {
                    database.updateInvoice(invoice);
                    mainHandler.post(this::loadInvoices);
                });
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Monto inválido", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private void exportTableToPDF() {
        if (invoiceList.isEmpty()) {
            Toast.makeText(this, "No hay facturas para exportar", Toast.LENGTH_SHORT).show();
            return;
        }

        InvoiceTablePDFGenerator pdfGenerator = new InvoiceTablePDFGenerator(this);
        String filename = pdfGenerator.generateInvoiceTable(invoiceList);

        if (filename != null) {
            Toast.makeText(this, "✅ Tabla exportada a PDF", Toast.LENGTH_LONG).show();
        }
    }

    private void showClearConfirmation() {
        if (invoiceList.isEmpty()) {
            Toast.makeText(this, "No hay facturas para eliminar", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Limpiar Todas las Facturas")
                .setMessage("¿Está seguro de eliminar TODAS las facturas? Esta acción no se puede deshacer.")
                .setPositiveButton("Eliminar Todo", (dialog, which) -> {
                    executor.execute(() -> {
                        database.clearAllInvoices();
                        mainHandler.post(this::loadInvoices);
                    });
                    Toast.makeText(this, "Todas las facturas eliminadas", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void showStatistics() {
        executor.execute(() -> {
            String stats = database.getStatistics();

            mainHandler.post(() -> {
                new AlertDialog.Builder(this)
                        .setTitle("📊 Estadísticas")
                        .setMessage(stats)
                        .setPositiveButton("OK", null)
                        .show();
            });
        });
    }

    private void showDebugDialog(String url) {
        new AlertDialog.Builder(this)
                .setTitle("Debug Scraping")
                .setMessage("No se encontró monto. ¿Desea ver información de debug?")
                .setPositiveButton("Ver Debug", (dialog, which) -> {
                    progressBar.setVisibility(View.VISIBLE);

                    executor.execute(() -> {
                        try {
                            String debugInfo = InvoiceScraper.debugScraping(url);

                            mainHandler.post(() -> {
                                progressBar.setVisibility(View.GONE);

                                AlertDialog.Builder debugDialog = new AlertDialog.Builder(this);
                                debugDialog.setTitle("Información de Debug");

                                ScrollView scrollView = new ScrollView(this);
                                TextView textView = new TextView(this);
                                textView.setText(debugInfo);
                                textView.setPadding(20, 20, 20, 20);
                                textView.setTextIsSelectable(true);
                                scrollView.addView(textView);

                                debugDialog.setView(scrollView);
                                debugDialog.setPositiveButton("OK", null);
                                debugDialog.show();
                            });
                        } catch (Exception e) {
                            mainHandler.post(() -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(this, "Error en debug: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
        if (database != null) {
            database.close();
        }
    }

// ===== MÉTODOS PARA CREAR FACTURAS FICTICIAS =====

    private InvoiceDatabase.Invoice crearFactura1() {
        InvoiceDatabase.Invoice factura = new InvoiceDatabase.Invoice();
        factura.invoiceNumber = "FAC-2024-001";
        factura.title = "Factura de Venta - Supermercado Central";
        factura.amount = 1500.50;
        factura.currency = "Bs.";
        factura.date = "01/11/2024";
        factura.url = "https://supermercado-central.bo/factura/001";
        factura.notes = "Compra de abarrotes y productos de limpieza";
        return factura;
    }

    private InvoiceDatabase.Invoice crearFactura2() {
        InvoiceDatabase.Invoice factura = new InvoiceDatabase.Invoice();
        factura.invoiceNumber = "FAC-2024-002";
        factura.title = "Factura de Servicios - Internet Rápido Bolivia";
        factura.amount = 250.00;
        factura.currency = "Bs.";
        factura.date = "05/11/2024";
        factura.url = "https://internetrapido.bo/factura/empresa-xyz";
        factura.notes = "Servicio de internet 100 Mbps mensual";
        return factura;
    }

    private InvoiceDatabase.Invoice crearFactura3() {
        InvoiceDatabase.Invoice factura = new InvoiceDatabase.Invoice();
        factura.invoiceNumber = "FAC-2024-003";
        factura.title = "Factura de Importación - Aduana La Paz";
        factura.amount = 5000.75;
        factura.currency = "USD";
        factura.date = "08/11/2024";
        factura.url = "https://aduana.gob.bo/tramite/2024-003";
        factura.notes = "Importación de equipos electrónicos - 10 unidades";
        return factura;
    }

    private InvoiceDatabase.Invoice crearFactura4() {
        InvoiceDatabase.Invoice factura = new InvoiceDatabase.Invoice();
        factura.invoiceNumber = "FAC-2024-004";
        factura.title = "Factura de Combustible - Petrobras Bolivia";
        factura.amount = 850.00;
        factura.currency = "Bs.";
        factura.date = "10/11/2024";
        factura.url = "https://petrobras.com.bo/factura/distribuidor";
        factura.notes = "Suministro de gasolina para vehículos empresa - 500 litros";
        return factura;
    }

    private InvoiceDatabase.Invoice crearFactura5() {
        InvoiceDatabase.Invoice factura = new InvoiceDatabase.Invoice();
        factura.invoiceNumber = "FAC-2024-005";
        factura.title = "Factura de Servicios - Auditoría Contable SAC";
        factura.amount = 3200.00;
        factura.currency = "Bs.";
        factura.date = "12/11/2024";
        factura.url = "https://auditoria-contable.bo/servicios/empresa";
        factura.notes = "Servicios de auditoría externa - Gestión 2024";
        return factura;
    }

    private InvoiceDatabase.Invoice crearFactura6() {
        InvoiceDatabase.Invoice factura = new InvoiceDatabase.Invoice();
        factura.invoiceNumber = "FAC-2024-006";
        factura.title = "Factura de Consultoría IT - Tech Solutions";
        factura.amount = 4500.00;
        factura.currency = "Bs.";
        factura.date = "15/11/2024";
        factura.url = "https://techsolutions.bo/servicios/desarrollo";
        factura.notes = "Desarrollo de aplicación móvil - Contador Bolivia";
        return factura;
    }

    // MÉTODO PRINCIPAL
    private void cargarFacturasDemo() {
        try {
            // Limpiar BD
            database.clearAllInvoices();

            // Insertar facturas
            database.insertInvoice(crearFactura1());
            database.insertInvoice(crearFactura2());
            database.insertInvoice(crearFactura3());
            database.insertInvoice(crearFactura4());
            database.insertInvoice(crearFactura5());
            database.insertInvoice(crearFactura6());

            // Actualizar UI
            loadInvoices();

            Toast.makeText(this,
                    "✅ 6 facturas de demo cargadas correctamente",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Error al cargar facturas: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }

    }
}