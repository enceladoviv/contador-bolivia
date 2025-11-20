package com.example.contadorbolivia;


import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class InvoiceAdapter extends RecyclerView.Adapter<InvoiceAdapter.InvoiceViewHolder> {

    private List<InvoiceDatabase.Invoice> invoices;
    private OnInvoiceClickListener listener;

    public interface OnInvoiceClickListener {
        void onDeleteClick(int position);
        void onEditClick(int position);
    }

    public InvoiceAdapter(List<InvoiceDatabase.Invoice> invoices, OnInvoiceClickListener listener) {
        this.invoices = invoices;
        this.listener = listener;
    }

    @NonNull
    @Override
    public InvoiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_invoice, parent, false);
        return new InvoiceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull InvoiceViewHolder holder, int position) {
        InvoiceDatabase.Invoice invoice = invoices.get(position);

        // Número de factura o título
        if (invoice.invoiceNumber != null && !invoice.invoiceNumber.isEmpty()) {
            holder.tvInvoiceNumber.setText("Factura: " + invoice.invoiceNumber);
        } else if (invoice.title != null && !invoice.title.isEmpty()) {
            holder.tvInvoiceNumber.setText(invoice.title.length() > 40 ?
                    invoice.title.substring(0, 40) + "..." : invoice.title);
        } else {
            holder.tvInvoiceNumber.setText("Factura #" + invoice.id);
        }

        // Monto
        holder.tvAmount.setText(String.format("%s %.2f", invoice.currency, invoice.amount));

        // Fecha
        String dateText = "";
        if (invoice.date != null && !invoice.date.isEmpty()) {
            dateText = "Fecha factura: " + invoice.date + "\n";
        }
        dateText += "Scrapeado: " + invoice.scrapedDate.substring(0, 16);
        holder.tvDate.setText(dateText);

        // URL (acortada)
        String shortUrl = invoice.url.length() > 50 ?
                invoice.url.substring(0, 50) + "..." : invoice.url;
        holder.tvUrl.setText(shortUrl);

        // Notas
        if (invoice.notes != null && !invoice.notes.isEmpty()) {
            holder.tvNotes.setText("📝 " + invoice.notes);
            holder.tvNotes.setVisibility(View.VISIBLE);
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }

        // Botones
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(position);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return invoices.size();
    }

    static class InvoiceViewHolder extends RecyclerView.ViewHolder {
        TextView tvInvoiceNumber, tvAmount, tvDate, tvUrl, tvNotes;
        ImageButton btnEdit, btnDelete;

        public InvoiceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvInvoiceNumber = itemView.findViewById(R.id.tvInvoiceNumber);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvUrl = itemView.findViewById(R.id.tvUrl);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}