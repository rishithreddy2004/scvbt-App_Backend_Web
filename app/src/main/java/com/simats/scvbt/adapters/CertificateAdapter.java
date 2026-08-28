package com.simats.scvbt.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.simats.scvbt.R;
import com.simats.scvbt.databinding.ItemRecordBinding;
import com.simats.scvbt.models.Certificate;
import java.util.List;
import java.util.Locale;

public class CertificateAdapter extends RecyclerView.Adapter<CertificateAdapter.Holder> {
    public interface Listener { void open(Certificate certificate); }

    private final List<Certificate> data;
    private final Listener listener;

    public CertificateAdapter(List<Certificate> data, Listener listener) {
        this.data = data;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemRecordBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Certificate certificate = data.get(position);
        String status = certificate.status.name();
        holder.binding.recordIcon.setImageResource(R.drawable.ic_record_document);
        String displayTitle = formatTitle(certificate);
        holder.binding.recordTitle.setText(displayTitle);
        holder.binding.recordSubtitle.setText(formatSubtitle(certificate));
        holder.binding.recordStatus.setText(status);
        styleStatus(holder, certificate.status);

        boolean actionable = listener != null;
        holder.binding.recordChevron.setVisibility(actionable ? View.VISIBLE : View.GONE);
        holder.itemView.setClickable(actionable);
        holder.itemView.setFocusable(actionable);
        holder.itemView.setContentDescription(displayTitle + ", issued by " + certificate.issuer
                + ", " + certificate.year + ", " + status.toLowerCase(Locale.ROOT)
                + (actionable ? ". Open credential" : ""));
        holder.itemView.setOnClickListener(actionable ? view -> listener.open(certificate) : null);
    }

    private String formatTitle(Certificate c) {
        if (c == null) return "Certificate";
        String type = (c.certificateType == null || c.certificateType.isEmpty()) ? "Degree Certificate" : c.certificateType;
        String degree = c.title;
        if (degree == null || degree.isEmpty() || "Certificate".equalsIgnoreCase(degree)) return type;
        if (degree.equalsIgnoreCase(type) || degree.toLowerCase().contains("certificate")) return degree;
        return type + " (" + degree + ")";
    }

    private String formatSubtitle(Certificate c) {
        if (c == null) return "";
        java.util.List<String> parts = new java.util.ArrayList<>();
        if (c.issuer != null && !c.issuer.isEmpty()) parts.add(c.issuer);
        if (c.year != null && !c.year.isEmpty() && !"0".equals(c.year)) parts.add(c.year);
        String h = shortHash(c.hash);
        if (h != null && !h.isEmpty()) parts.add(h);
        return String.join("  •  ", parts);
    }

    private void styleStatus(Holder holder, Certificate.Status status) {
        int color;
        int background;
        if (status == Certificate.Status.VERIFIED) {
            color = R.color.scvbt_success;
            background = R.drawable.bg_status_success;
        } else if (status == Certificate.Status.PENDING) {
            color = R.color.scvbt_warning;
            background = R.drawable.bg_status_warning;
        } else {
            color = R.color.scvbt_error;
            background = R.drawable.bg_status_error;
        }
        holder.binding.recordStatus.setTextColor(holder.itemView.getContext().getColor(color));
        holder.binding.recordStatus.setBackgroundResource(background);
    }

    @Override public int getItemCount() { return data.size(); }

    private String shortHash(String hash) {
        return hash.length() > 18 ? hash.substring(0, 8) + "..." + hash.substring(hash.length() - 4) : hash;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemRecordBinding binding;
        Holder(ItemRecordBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
}
