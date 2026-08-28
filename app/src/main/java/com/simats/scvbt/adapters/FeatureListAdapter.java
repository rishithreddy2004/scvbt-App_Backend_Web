package com.simats.scvbt.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.simats.scvbt.databinding.ItemRecordBinding;
import com.simats.scvbt.R;

public class FeatureListAdapter extends ListAdapter<String, FeatureListAdapter.Holder> {
    public interface Listener {
        void onClick(String row, int position);
    }

    private final Listener listener;

    public FeatureListAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<String> DIFF = new DiffUtil.ItemCallback<String>() {
        @Override
        public boolean areItemsTheSame(@NonNull String first, @NonNull String second) {
            return first.split("\\|", -1)[0].equals(second.split("\\|", -1)[0]);
        }

        @Override
        public boolean areContentsTheSame(@NonNull String first, @NonNull String second) {
            return first.equals(second);
        }
    };

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemRecordBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        String row = getItem(position);
        String[] fields = row.split("\\|", -1);
        String title = fields[0];
        String subtitle = fields.length > 1 ? fields[1] : "";
        String status = fields.length > 2 ? fields[2] : "";
        boolean actionable = listener != null;

        holder.binding.recordTitle.setText(title);
        holder.binding.recordSubtitle.setText(subtitle);
        holder.binding.recordStatus.setText(status.isEmpty() ? "" : "Status: " + status);
        bindStatus(holder, status);
        holder.binding.recordChevron.setVisibility(actionable ? android.view.View.VISIBLE : android.view.View.GONE);
        holder.itemView.setClickable(actionable);
        holder.itemView.setFocusable(actionable);
        if (!actionable) holder.itemView.setForeground(null);
        holder.itemView.setContentDescription(joinAnnouncement(title, subtitle, status, actionable));
        holder.itemView.setOnClickListener(actionable ? view -> {
            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION) {
                listener.onClick(row, currentPosition);
            }
        } : null);
    }

    private void bindStatus(Holder holder, String status) {
        holder.binding.recordStatus.setVisibility(status.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
        String normalized = status.toUpperCase(java.util.Locale.ROOT);
        int color = R.color.scvbt_text_secondary;
        int background = 0;
        if (normalized.contains("VERIFIED") || normalized.contains("CONFIRMED") || normalized.contains("ACTIVE") || normalized.contains("READ") || normalized.contains("TOP")) {
            color = R.color.scvbt_success;
            background = R.drawable.bg_status_success;
        } else if (normalized.contains("PENDING") || normalized.contains("NEW") || normalized.contains("WRITE") || normalized.contains("ISSUE") || normalized.contains("RECORD")) {
            color = R.color.scvbt_warning;
            background = R.drawable.bg_status_warning;
        } else if (normalized.contains("REVOKED") || normalized.contains("FAILED") || normalized.contains("ERROR")) {
            color = R.color.scvbt_error;
            background = R.drawable.bg_status_error;
        }
        holder.binding.recordStatus.setTextColor(holder.itemView.getContext().getColor(color));
        holder.binding.recordStatus.setBackgroundResource(background);
    }

    private String joinAnnouncement(String title, String subtitle, String status, boolean actionable) {
        StringBuilder announcement = new StringBuilder(title);
        if (!subtitle.isEmpty()) announcement.append(", ").append(subtitle);
        if (!status.isEmpty()) announcement.append(", status: ").append(status);
        if (actionable) announcement.append(". Open item");
        return announcement.toString();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemRecordBinding binding;

        Holder(ItemRecordBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
