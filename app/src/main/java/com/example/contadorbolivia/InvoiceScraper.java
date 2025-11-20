package com.example.contadorbolivia;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Clase para hacer web scraping de facturas online
 * Detecta automáticamente montos en páginas web
 */
public class InvoiceScraper {

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36";
    private static final int TIMEOUT = 15000;

    /**
     * Clase interna para almacenar información de la factura
     */
    public static class InvoiceData {
        public String url;
        public String title;
        public double amount;
        public String currency;
        public String rawText;
        public String date;
        public String invoiceNumber;

        public InvoiceData(String url) {
            this.url = url;
            this.currency = "Bs."; // Por defecto bolivianos
        }

        @Override
        public String toString() {
            return String.format("Factura: %s\nMonto: %s %.2f\nURL: %s",
                    invoiceNumber != null ? invoiceNumber : "N/A",
                    currency, amount, url);
        }
    }

    /**
     * Scraping principal de la factura
     */
    public static InvoiceData scrapeInvoice(String url) throws IOException {
        InvoiceData invoice = new InvoiceData(url);

        try {
            // Obtener el documento HTML
            Document doc = Jsoup.connect(url)
                    .userAgent(USER_AGENT)
                    .timeout(TIMEOUT)
                    .followRedirects(true)
                    .get();

            // Obtener título de la página
            invoice.title = doc.title();

            // Buscar número de factura
            invoice.invoiceNumber = findInvoiceNumber(doc);

            // Buscar fecha
            invoice.date = findDate(doc);

            // Buscar monto - Estrategia múltiple
            List<Double> possibleAmounts = new ArrayList<>();

            // Estrategia 1: Buscar por palabras clave
            possibleAmounts.addAll(findAmountsByKeywords(doc));

            // Estrategia 2: Buscar en tablas
            possibleAmounts.addAll(findAmountsInTables(doc));

            // Estrategia 3: Buscar patrones de moneda
            possibleAmounts.addAll(findAmountsByCurrencyPattern(doc));

            // Estrategia 4: Buscar en elementos con clases comunes
            possibleAmounts.addAll(findAmountsByCommonClasses(doc));

            // Seleccionar el monto más probable (generalmente el mayor)
            if (!possibleAmounts.isEmpty()) {
                invoice.amount = selectMostLikelyAmount(possibleAmounts);
            }

            // Detectar moneda
            invoice.currency = detectCurrency(doc);

        } catch (IOException e) {
            throw new IOException("Error al obtener la factura: " + e.getMessage());
        }

        return invoice;
    }

    /**
     * Busca montos por palabras clave comunes en facturas
     */
    private static List<Double> findAmountsByKeywords(Document doc) {
        List<Double> amounts = new ArrayList<>();

        String[] keywords = {
                "total", "monto", "importe", "amount", "price", "precio",
                "subtotal", "total a pagar", "total factura", "monto total",
                "valor", "suma", "cantidad"
        };

        for (String keyword : keywords) {
            // Buscar en todo el texto
            Elements elements = doc.getElementsContainingOwnText(keyword);

            for (Element element : elements) {
                String text = element.text();
                List<Double> numbersInText = extractNumbers(text);
                amounts.addAll(numbersInText);
            }
        }

        return amounts;
    }

    /**
     * Busca montos en tablas HTML
     */
    private static List<Double> findAmountsInTables(Document doc) {
        List<Double> amounts = new ArrayList<>();

        Elements tables = doc.select("table");

        for (Element table : tables) {
            Elements rows = table.select("tr");

            for (Element row : rows) {
                String rowText = row.text().toLowerCase();

                // Si la fila contiene palabras clave de total
                if (rowText.contains("total") || rowText.contains("monto") ||
                        rowText.contains("importe") || rowText.contains("amount")) {

                    Elements cells = row.select("td, th");
                    for (Element cell : cells) {
                        amounts.addAll(extractNumbers(cell.text()));
                    }
                }
            }
        }

        return amounts;
    }

    /**
     * Busca montos por patrones de moneda (Bs., $, etc.)
     */
    private static List<Double> findAmountsByCurrencyPattern(Document doc) {
        List<Double> amounts = new ArrayList<>();

        // Patrones para diferentes monedas
        String[] patterns = {
                "Bs\\.?\\s*([0-9,\\.]+)",           // Bs. 1,234.56
                "\\$\\s*([0-9,\\.]+)",               // $ 1,234.56
                "BOB\\s*([0-9,\\.]+)",               // BOB 1234.56
                "([0-9,\\.]+)\\s*Bs\\.?",           // 1,234.56 Bs.
                "([0-9,\\.]+)\\s*bolivianos?"       // 1234 bolivianos
        };

        String fullText = doc.text();

        for (String patternStr : patterns) {
            Pattern pattern = Pattern.compile(patternStr);
            Matcher matcher = pattern.matcher(fullText);

            while (matcher.find()) {
                String numberStr = matcher.group(1);
                try {
                    double amount = parseAmount(numberStr);
                    if (amount > 0) {
                        amounts.add(amount);
                    }
                } catch (Exception e) {
                    // Ignorar errores de parseo
                }
            }
        }

        return amounts;
    }

    /**
     * Busca en clases CSS comunes para facturas
     */
    private static List<Double> findAmountsByCommonClasses(Document doc) {
        List<Double> amounts = new ArrayList<>();

        String[] commonClasses = {
                ".total", ".amount", ".price", ".monto", ".importe",
                ".invoice-total", ".grand-total", ".final-amount",
                ".total-amount", ".payment-total", ".subtotal",
                "#total", "#amount", "#monto", "#precio"
        };

        for (String selector : commonClasses) {
            Elements elements = doc.select(selector);

            for (Element element : elements) {
                amounts.addAll(extractNumbers(element.text()));
            }
        }

        return amounts;
    }

    /**
     * Extrae todos los números de un texto
     */
    private static List<Double> extractNumbers(String text) {
        List<Double> numbers = new ArrayList<>();

        // Patrón para números con separadores
        // Ejemplos: 1234, 1,234, 1234.56, 1.234,56
        Pattern pattern = Pattern.compile("([0-9]{1,3}(?:[,.]?[0-9]{3})*(?:[,.]?[0-9]{2})?)");
        Matcher matcher = pattern.matcher(text);

        while (matcher.find()) {
            String numberStr = matcher.group(1);
            try {
                double number = parseAmount(numberStr);
                // Filtrar números muy pequeños (probablemente no son montos)
                if (number >= 1) {
                    numbers.add(number);
                }
            } catch (Exception e) {
                // Ignorar errores de parseo
            }
        }

        return numbers;
    }

    /**
     * Parsea un string de monto a double
     */
    private static double parseAmount(String amountStr) {
        // Limpiar el string
        amountStr = amountStr.trim();

        // Detectar el formato (1,234.56 vs 1.234,56)
        boolean usesCommaAsDecimal = false;

        int lastComma = amountStr.lastIndexOf(',');
        int lastDot = amountStr.lastIndexOf('.');

        // Si la coma está después del punto, es decimal europeo
        if (lastComma > lastDot) {
            usesCommaAsDecimal = true;
        }

        if (usesCommaAsDecimal) {
            // Formato europeo: 1.234,56
            amountStr = amountStr.replace(".", "");  // Quitar separador de miles
            amountStr = amountStr.replace(",", "."); // Convertir coma decimal a punto
        } else {
            // Formato americano: 1,234.56
            amountStr = amountStr.replace(",", "");  // Quitar separador de miles
        }

        return Double.parseDouble(amountStr);
    }

    /**
     * Selecciona el monto más probable de una lista
     */
    private static double selectMostLikelyAmount(List<Double> amounts) {
        if (amounts.isEmpty()) return 0.0;

        // Estrategia: retornar el monto más grande
        // (generalmente el total es el número más grande en una factura)
        double maxAmount = 0;
        for (Double amount : amounts) {
            if (amount > maxAmount) {
                maxAmount = amount;
            }
        }

        return maxAmount;
    }

    /**
     * Busca el número de factura
     */
    private static String findInvoiceNumber(Document doc) {
        String[] keywords = {
                "factura", "invoice", "número", "number", "nro", "no\\.",
                "folio", "comprobante"
        };

        for (String keyword : keywords) {
            Elements elements = doc.getElementsContainingOwnText(keyword);

            for (Element element : elements) {
                String text = element.text();

                // Buscar patrón de número
                Pattern pattern = Pattern.compile(keyword + "[^0-9]*([0-9A-Z\\-]+)",
                        Pattern.CASE_INSENSITIVE);
                Matcher matcher = pattern.matcher(text);

                if (matcher.find()) {
                    return matcher.group(1);
                }
            }
        }

        return null;
    }

    /**
     * Busca la fecha en la factura
     */
    private static String findDate(Document doc) {
        // Patrón para fechas: dd/mm/yyyy, dd-mm-yyyy, yyyy-mm-dd
        Pattern pattern = Pattern.compile(
                "(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{2,4}[/-]\\d{1,2}[/-]\\d{1,2})"
        );

        Matcher matcher = pattern.matcher(doc.text());

        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }

    /**
     * Detecta la moneda usada en la factura
     */
    private static String detectCurrency(Document doc) {
        String text = doc.text().toLowerCase();

        if (text.contains("bs.") || text.contains("bolivianos") || text.contains("bob")) {
            return "Bs.";
        } else if (text.contains("usd") || text.contains("dólares") || text.contains("$")) {
            return "USD";
        } else if (text.contains("eur") || text.contains("€")) {
            return "EUR";
        }

        return "Bs."; // Por defecto
    }

    /**
     * Método de prueba para depuración
     */
    public static String debugScraping(String url) throws IOException {
        StringBuilder debug = new StringBuilder();

        try {
            Document doc = Jsoup.connect(url)
                    .userAgent(USER_AGENT)
                    .timeout(TIMEOUT)
                    .get();

            debug.append("=== DEBUG SCRAPING ===\n\n");
            debug.append("Título: ").append(doc.title()).append("\n\n");

            debug.append("Montos encontrados por palabra clave:\n");
            List<Double> keywordAmounts = findAmountsByKeywords(doc);
            for (Double amount : keywordAmounts) {
                debug.append("  - ").append(amount).append("\n");
            }

            debug.append("\nMontos encontrados en tablas:\n");
            List<Double> tableAmounts = findAmountsInTables(doc);
            for (Double amount : tableAmounts) {
                debug.append("  - ").append(amount).append("\n");
            }

            debug.append("\nMontos encontrados por patrón de moneda:\n");
            List<Double> currencyAmounts = findAmountsByCurrencyPattern(doc);
            for (Double amount : currencyAmounts) {
                debug.append("  - ").append(amount).append("\n");
            }

            debug.append("\nElementos con clases comunes:\n");
            List<Double> classAmounts = findAmountsByCommonClasses(doc);
            for (Double amount : classAmounts) {
                debug.append("  - ").append(amount).append("\n");
            }

        } catch (IOException e) {
            debug.append("Error: ").append(e.getMessage());
        }

        return debug.toString();
    }
}