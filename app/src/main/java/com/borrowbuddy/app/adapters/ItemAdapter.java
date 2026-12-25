package com.borrowbuddy.app.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.models.Item;
import com.borrowbuddy.app.utils.ItemConstants;

import java.util.ArrayList;
import java.util.List;

/** RecyclerView adapter for browsing available items on Home and Browse screens. */
public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ItemViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Item item);
    }

    private final List<Item> items = new ArrayList<>();
    private final String currentUserId;
    private final OnItemClickListener listener;

    public ItemAdapter(String currentUserId, OnItemClickListener listener) {
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    public void setItems(List<Item> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_card, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        Item item = items.get(position);
        Context context = holder.itemView.getContext();

        String name = ItemConstants.safeText(item.getName());
        String desc = ItemConstants.safeText(item.getDescription());
        String category = ItemConstants.safeText(item.getCategory());
        String condition = ItemConstants.safeText(item.getCondition());

        holder.textItemName.setText(name.isEmpty() ? context.getString(R.string.category_other) : name);
        holder.textItemDescription.setText(desc);
        holder.textItemDescription.setVisibility(desc.isEmpty() ? View.GONE : View.VISIBLE);
        holder.textItemCategory.setText(category.isEmpty() ? context.getString(R.string.category_other) : category);
        holder.textItemCondition.setText(condition);

        boolean available = ItemConstants.isAvailable(item);
        holder.textAvailability.setText(available ? R.string.status_available : R.string.status_unavailable);
        holder.textAvailability.setBackgroundResource(
                available ? R.drawable.bg_badge_available : R.drawable.bg_badge_unavailable);
        holder.textAvailability.setTextColor(ContextCompat.getColor(
                context, available ? R.color.status_available_text : R.color.status_unavailable_text));

        holder.textYourItemBadge.setVisibility(
                ItemConstants.isOwner(item, currentUserId) ? View.VISIBLE : View.GONE);

        ItemConstants.bindCategoryPlaceholder(context, holder.imageCategoryIcon, category);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        final ImageView imageCategoryIcon;
        final TextView textItemName;
        final TextView textYourItemBadge;
        final TextView textItemDescription;
        final TextView textItemCategory;
        final TextView textItemCondition;
        final TextView textAvailability;

        ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            imageCategoryIcon = itemView.findViewById(R.id.imageCategoryIcon);
            textItemName = itemView.findViewById(R.id.textItemName);
            textYourItemBadge = itemView.findViewById(R.id.textYourItemBadge);
            textItemDescription = itemView.findViewById(R.id.textItemDescription);
            textItemCategory = itemView.findViewById(R.id.textItemCategory);
            textItemCondition = itemView.findViewById(R.id.textItemCondition);
            textAvailability = itemView.findViewById(R.id.textAvailability);
        }
    }
}
