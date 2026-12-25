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
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** RecyclerView adapter for the current user's own listings with Edit/Hide/Delete actions. */
public class MyListingAdapter extends RecyclerView.Adapter<MyListingAdapter.ListingViewHolder> {

    public interface ListingActionListener {
        void onItemClick(Item item);

        void onEditClick(Item item);

        void onToggleAvailabilityClick(Item item);

        void onDeleteClick(Item item);
    }

    private final List<Item> items = new ArrayList<>();
    private final ListingActionListener listener;

    public MyListingAdapter(ListingActionListener listener) {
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
    public ListingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_listing_card, parent, false);
        return new ListingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ListingViewHolder holder, int position) {
        Item item = items.get(position);
        Context context = holder.itemView.getContext();

        String name = ItemConstants.safeText(item.getName());
        String category = ItemConstants.safeText(item.getCategory());
        String condition = ItemConstants.safeText(item.getCondition());

        holder.textItemName.setText(name.isEmpty() ? context.getString(R.string.category_other) : name);
        holder.textItemMeta.setText(condition.isEmpty() ? category : category + " • " + condition);

        boolean available = ItemConstants.isAvailable(item);
        holder.textAvailability.setText(available ? R.string.status_available : R.string.status_unavailable);
        holder.textAvailability.setBackgroundResource(
                available ? R.drawable.bg_badge_available : R.drawable.bg_badge_unavailable);
        holder.textAvailability.setTextColor(ContextCompat.getColor(
                context, available ? R.color.status_available_text : R.color.status_unavailable_text));

        holder.buttonToggleAvailability.setText(
                available ? R.string.action_mark_unavailable : R.string.action_mark_available);

        ItemConstants.bindCategoryPlaceholder(context, holder.imageCategoryIcon, category);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });
        holder.buttonEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(item);
            }
        });
        holder.buttonToggleAvailability.setOnClickListener(v -> {
            if (listener != null) {
                listener.onToggleAvailabilityClick(item);
            }
        });
        holder.buttonDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ListingViewHolder extends RecyclerView.ViewHolder {
        final ImageView imageCategoryIcon;
        final TextView textItemName;
        final TextView textItemMeta;
        final TextView textAvailability;
        final MaterialButton buttonToggleAvailability;
        final MaterialButton buttonEdit;
        final MaterialButton buttonDelete;

        ListingViewHolder(@NonNull View itemView) {
            super(itemView);
            imageCategoryIcon = itemView.findViewById(R.id.imageCategoryIcon);
            textItemName = itemView.findViewById(R.id.textItemName);
            textItemMeta = itemView.findViewById(R.id.textItemMeta);
            textAvailability = itemView.findViewById(R.id.textAvailability);
            buttonToggleAvailability = itemView.findViewById(R.id.buttonToggleAvailability);
            buttonEdit = itemView.findViewById(R.id.buttonEdit);
            buttonDelete = itemView.findViewById(R.id.buttonDelete);
        }
    }
}
