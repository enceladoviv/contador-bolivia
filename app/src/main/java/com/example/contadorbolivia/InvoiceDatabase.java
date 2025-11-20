package com.example.contadorbolivia;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Base de datos SQLite para almacenar facturas scrapeadas
 */
public class InvoiceDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "contador_bolivia.db";
    private static final int DATABASE_VERSION = 1;

    // Tabla de facturas
    private static final String TABLE_INVOICES = "invoices";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_URL = "url";
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_AMOUNT = "amount";
    private static final String COLUMN_CURRENCY = "currency";
    private static final String COLUMN_INVOICE_NUMBER = "invoice_number";
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_SCRAPED_DATE = "scraped_date";
    private static final String COLUMN_NOTES = "notes";

    public InvoiceDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_INVOICES + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_URL + " TEXT NOT NULL, " +
                COLUMN_TITLE + " TEXT, " +
                COLUMN_AMOUNT + " REAL NOT NULL, " +
                COLUMN_CURRENCY + " TEXT DEFAULT 'Bs.', " +
                COLUMN_INVOICE_NUMBER + " TEXT, " +
                COLUMN_DATE + " TEXT, " +
                COLUMN_SCRAPED_DATE + " TEXT NOT NULL, " +
                COLUMN_NOTES + " TEXT" +
                ")";

        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_INVOICES);
        onCreate(db);
    }

    /**
     * Clase para representar una factura
     */
    public static class Invoice {
        public long id;
        public String url;
        public String title;
        public double amount;
        public String currency;
        public String invoiceNumber;
        public String date;
        public String scrapedDate;
        public String notes;

        public Invoice() {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                    new Locale("es", "BO"));
            this.scrapedDate = sdf.format(new Date());
            this.currency = "Bs.";
        }

        @Override
        public String toString() {
            return String.format("#%d - %s: %s %.2f (%s)",
                    id,
                    invoiceNumber != null ? invoiceNumber : "Sin número",
                    currency,
                    amount,
                    scrapedDate);
        }
    }

    /**
     * Insertar una factura en la base de datos
     */
    public long insertInvoice(Invoice invoice) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COLUMN_URL, invoice.url);
        values.put(COLUMN_TITLE, invoice.title);
        values.put(COLUMN_AMOUNT, invoice.amount);
        values.put(COLUMN_CURRENCY, invoice.currency);
        values.put(COLUMN_INVOICE_NUMBER, invoice.invoiceNumber);
        values.put(COLUMN_DATE, invoice.date);
        values.put(COLUMN_SCRAPED_DATE, invoice.scrapedDate);
        values.put(COLUMN_NOTES, invoice.notes);

        long id = db.insert(TABLE_INVOICES, null, values);
        db.close();

        return id;
    }

    /**
     * Insertar desde InvoiceScraper.InvoiceData
     */
    public long insertInvoiceData(InvoiceScraper.InvoiceData data) {
        Invoice invoice = new Invoice();
        invoice.url = data.url;
        invoice.title = data.title;
        invoice.amount = data.amount;
        invoice.currency = data.currency;
        invoice.invoiceNumber = data.invoiceNumber;
        invoice.date = data.date;

        return insertInvoice(invoice);
    }

    /**
     * Obtener todas las facturas
     */
    public List<Invoice> getAllInvoices() {
        List<Invoice> invoices = new ArrayList<>();

        String query = "SELECT * FROM " + TABLE_INVOICES +
                " ORDER BY " + COLUMN_SCRAPED_DATE + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(query, null);

        if (cursor.moveToFirst()) {
            do {
                Invoice invoice = cursorToInvoice(cursor);
                invoices.add(invoice);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return invoices;
    }

    /**
     * Obtener factura por ID
     */
    public Invoice getInvoiceById(long id) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(TABLE_INVOICES, null,
                COLUMN_ID + "=?",
                new String[]{String.valueOf(id)},
                null, null, null);

        Invoice invoice = null;
        if (cursor.moveToFirst()) {
            invoice = cursorToInvoice(cursor);
        }

        cursor.close();
        db.close();

        return invoice;
    }

    /**
     * Actualizar una factura
     */
    public int updateInvoice(Invoice invoice) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COLUMN_URL, invoice.url);
        values.put(COLUMN_TITLE, invoice.title);
        values.put(COLUMN_AMOUNT, invoice.amount);
        values.put(COLUMN_CURRENCY, invoice.currency);
        values.put(COLUMN_INVOICE_NUMBER, invoice.invoiceNumber);
        values.put(COLUMN_DATE, invoice.date);
        values.put(COLUMN_NOTES, invoice.notes);

        int rowsAffected = db.update(TABLE_INVOICES, values,
                COLUMN_ID + "=?",
                new String[]{String.valueOf(invoice.id)});

        db.close();

        return rowsAffected;
    }

    /**
     * Eliminar una factura
     */
    public int deleteInvoice(long id) {
        SQLiteDatabase db = this.getWritableDatabase();

        int rowsDeleted = db.delete(TABLE_INVOICES,
                COLUMN_ID + "=?",
                new String[]{String.valueOf(id)});

        db.close();

        return rowsDeleted;
    }

    /**
     * Buscar facturas por monto
     */
    public List<Invoice> searchByAmount(double minAmount, double maxAmount) {
        List<Invoice> invoices = new ArrayList<>();

        String query = "SELECT * FROM " + TABLE_INVOICES +
                " WHERE " + COLUMN_AMOUNT + " BETWEEN ? AND ?" +
                " ORDER BY " + COLUMN_AMOUNT + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(query,
                new String[]{String.valueOf(minAmount), String.valueOf(maxAmount)});

        if (cursor.moveToFirst()) {
            do {
                Invoice invoice = cursorToInvoice(cursor);
                invoices.add(invoice);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return invoices;
    }

    /**
     * Buscar facturas por fecha
     */
    public List<Invoice> searchByDate(String startDate, String endDate) {
        List<Invoice> invoices = new ArrayList<>();

        String query = "SELECT * FROM " + TABLE_INVOICES +
                " WHERE " + COLUMN_SCRAPED_DATE + " BETWEEN ? AND ?" +
                " ORDER BY " + COLUMN_SCRAPED_DATE + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(query, new String[]{startDate, endDate});

        if (cursor.moveToFirst()) {
            do {
                Invoice invoice = cursorToInvoice(cursor);
                invoices.add(invoice);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return invoices;
    }

    /**
     * Obtener el total de todas las facturas
     */
    public double getTotalAmount() {
        String query = "SELECT SUM(" + COLUMN_AMOUNT + ") as total FROM " + TABLE_INVOICES;

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(query, null);

        double total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(cursor.getColumnIndexOrThrow("total"));
        }

        cursor.close();
        db.close();

        return total;
    }

    /**
     * Obtener estadísticas
     */
    public String getStatistics() {
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT " +
                "COUNT(*) as count, " +
                "SUM(" + COLUMN_AMOUNT + ") as total, " +
                "AVG(" + COLUMN_AMOUNT + ") as average, " +
                "MIN(" + COLUMN_AMOUNT + ") as min, " +
                "MAX(" + COLUMN_AMOUNT + ") as max " +
                "FROM " + TABLE_INVOICES;

        Cursor cursor = db.rawQuery(query, null);

        StringBuilder stats = new StringBuilder();
        if (cursor.moveToFirst()) {
            int count = cursor.getInt(cursor.getColumnIndexOrThrow("count"));
            double total = cursor.getDouble(cursor.getColumnIndexOrThrow("total"));
            double average = cursor.getDouble(cursor.getColumnIndexOrThrow("average"));
            double min = cursor.getDouble(cursor.getColumnIndexOrThrow("min"));
            double max = cursor.getDouble(cursor.getColumnIndexOrThrow("max"));

            stats.append("Total Facturas: ").append(count).append("\n");
            stats.append("Suma Total: Bs. ").append(String.format("%.2f", total)).append("\n");
            stats.append("Promedio: Bs. ").append(String.format("%.2f", average)).append("\n");
            stats.append("Mínimo: Bs. ").append(String.format("%.2f", min)).append("\n");
            stats.append("Máximo: Bs. ").append(String.format("%.2f", max));
        }

        cursor.close();
        db.close();

        return stats.toString();
    }

    /**
     * Limpiar todas las facturas
     */
    public void clearAllInvoices() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_INVOICES, null, null);
        db.close();
    }

    /**
     * Convertir cursor a objeto Invoice
     */
    private Invoice cursorToInvoice(Cursor cursor) {
        Invoice invoice = new Invoice();

        invoice.id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
        invoice.url = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_URL));
        invoice.title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
        invoice.amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT));
        invoice.currency = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CURRENCY));
        invoice.invoiceNumber = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_INVOICE_NUMBER));
        invoice.date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE));
        invoice.scrapedDate = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SCRAPED_DATE));
        invoice.notes = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTES));

        return invoice;
    }
}