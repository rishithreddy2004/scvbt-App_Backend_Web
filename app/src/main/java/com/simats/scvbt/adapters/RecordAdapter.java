package com.simats.scvbt.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.simats.scvbt.R;
import com.simats.scvbt.databinding.ItemRecordBinding;
import java.util.List;
import java.util.Locale;

public class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.Holder> {
    public interface Listener { void onClick(int position); }

    private final List<String> rows;
    private final Listener listener;

    public RecordAdapter(List<String> rows, Listener listener) {
        this.rows = rows;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemRecordBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        String[] fields = rows.get(position).split("\\|", -1);
        String title = fields[0];
        String subtitle = fields.length > 1 ? fields[1] : "";
        String status = fields.length > 2 ? fields[2] : "";
        String type = fields.length > 3 ? fields[3] : "document";

        holder.binding.recordTitle.setText(title);
        holder.binding.recordSubtitle.setText(subtitle);
        holder.binding.recordStatus.setText(status);
        holder.binding.recordStatus.setVisibility(status.isEmpty() ? View.GONE : View.VISIBLE);
        holder.binding.recordIcon.setImageResource(iconFor(type));
        bindStatus(holder, status);
        holder.binding.recordChevron.setVisibility(listener == null ? View.GONE : View.VISIBLE);
        holder.itemView.setClickable(listener != null);
        holder.itemView.setFocusable(listener != null);
        holder.itemView.setContentDescription(accessibilityLabel(title, subtitle, status));
        holder.itemView.setOnClickListener(listener == null ? null : view -> {
            int current = holder.getBindingAdapterPosition();
            if (current != RecyclerView.NO_POSITION) listener.onClick(current);
        });
    }

    private int iconFor(String type) {
        if ("block".equals(type) || "network".equals(type)) return R.drawable.ic_record_block;
        if ("account".equals(type)) return R.drawable.ic_record_account;
        if ("settings".equals(type)) return R.drawable.ic_record_settings;
        if ("history".equals(type)) return R.drawable.ic_profile_history;
        if ("wallet".equals(type)) return R.drawable.ic_profile_wallet;
        if ("security".equals(type)) return R.drawable.ic_profile_security;
        if ("notifications".equals(type)) return R.drawable.ic_profile_notifications;
        if ("help".equals(type)) return R.drawable.ic_profile_help;
        if ("about".equals(type)) return R.drawable.ic_profile_about;
        if ("logout".equals(type)) return R.drawable.ic_profile_logout;
        return R.drawable.ic_record_document;
    }

    private void bindStatus(Holder holder, String status) {
        String normalized = status.toUpperCase(Locale.ROOT);
        int color = R.color.scvbt_text_secondary;
        int background = 0;
        if (normalized.contains("CONFIRMED") || normalized.contains("OPERATIONAL") || normalized.contains("VERIFIED") || normalized.contains("VALID") || normalized.contains("REGISTERED")) {
            color = R.color.scvbt_success;
            background = R.drawable.bg_status_success;
        } else if (normalized.contains("PROGRESS") || normalized.contains("TOOL") || normalized.contains("PENDING")) {
            color = R.color.scvbt_warning;
            background = R.drawable.bg_status_warning;
        }
        holder.binding.recordStatus.setTextColor(holder.itemView.getContext().getColor(color));
        holder.binding.recordStatus.setBackgroundResource(background);
    }

    private String accessibilityLabel(String title, String subtitle, String status) {
        StringBuilder label = new StringBuilder(title);
        if (!subtitle.isEmpty()) label.append(", ").append(subtitle);
        if (!status.isEmpty()) label.append(", ").append(status.toLowerCase(Locale.ROOT));
        if (listener != null) label.append(". Open");
        return label.toString();
    }

    @Override public int getItemCount() { return rows.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemRecordBinding binding;
        Holder(ItemRecordBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
}
