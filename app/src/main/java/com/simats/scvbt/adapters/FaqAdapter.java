package com.simats.scvbt.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.simats.scvbt.databinding.ItemFaqBinding;
import com.simats.scvbt.models.FaqItem;

public class FaqAdapter extends ListAdapter<FaqItem, FaqAdapter.Holder> {
    public FaqAdapter() {
        super(DIFF);
    }

    private static final DiffUtil.ItemCallback<FaqItem> DIFF = new DiffUtil.ItemCallback<FaqItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull FaqItem first, @NonNull FaqItem second) {
            return first.question.equals(second.question);
        }

        @Override
        public boolean areContentsTheSame(@NonNull FaqItem first, @NonNull FaqItem second) {
            return first.expanded == second.expanded && first.answer.equals(second.answer);
        }
    };

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemFaqBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        FaqItem item = getItem(position);
        holder.binding.question.setText(item.question);
        holder.binding.answer.setText(item.answer);
        holder.binding.answer.setVisibility(item.expanded ? View.VISIBLE : View.GONE);
        holder.binding.chevron.animate().cancel();
        holder.binding.chevron.setRotation(item.expanded ? 90f : 0f);

        holder.itemView.setContentDescription(item.expanded
                ? item.question + ". Answer: " + item.answer
                : item.question);
        ViewCompat.setStateDescription(holder.itemView, item.expanded ? "Expanded" : "Collapsed");
        holder.itemView.setOnClickListener(view -> {
            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION) {
                item.expanded = !item.expanded;
                notifyItemChanged(currentPosition);
            }
        });
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemFaqBinding binding;

        Holder(ItemFaqBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
