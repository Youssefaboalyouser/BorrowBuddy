package com.borrowbuddy.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.models.Item;
import com.borrowbuddy.app.models.User;
import com.borrowbuddy.app.repositories.ItemRepository;
import com.borrowbuddy.app.utils.ItemConstants;
import com.borrowbuddy.app.utils.Navigation;
import com.borrowbuddy.app.utils.ScreenInsets;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

/**
 * Displays item details, owner info, and role-appropriate actions:
 * - Borrow button for other students (hands off to Yasin's Borrow Request screen).
 * - Edit, availability toggle, and Delete buttons for the item owner only.
 */
public class ItemDetailsActivity extends AppCompatActivity {

    private ItemRepository repository;
    private String currentUserId;
    private String itemId;
    private Item currentItem;

    private View progressBar;
    private View layoutError;
    private TextView textError;
    private View scrollContent;
    private View layoutActions;

    private ImageView imageHero;
    private TextView textAvailabilityBadge;
    private TextView textImageUrlNote;
    private TextView textItemName;
    private TextView textCategory;
    private TextView textCondition;
    private TextView textListedDate;
    private TextView textDescription;

    private TextView textOwnerName;
    private TextView textOwnerMeta;
    private TextView textOwnerRating;
    private TextView textOwnerHint;

    private MaterialButton buttonBorrow;
    private View layoutOwnerActions;
    private MaterialButton buttonToggleAvailability;
    private MaterialButton buttonEdit;
    private MaterialButton buttonDelete;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_details);
        ScreenInsets.apply(findViewById(R.id.detailsRoot));

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Navigation.openAsNewStart(this, LoginActivity.class);
            return;
        }
        currentUserId = user.getUid();
        repository = new ItemRepository();
        itemId = getIntent().getStringExtra(ItemConstants.EXTRA_ITEM_ID);

        progressBar = findViewById(R.id.progressBar);
        layoutError = findViewById(R.id.layoutError);
        textError = findViewById(R.id.textError);
        scrollContent = findViewById(R.id.scrollContent);
        layoutActions = findViewById(R.id.layoutActions);

        imageHero = findViewById(R.id.imageHero);
        textAvailabilityBadge = findViewById(R.id.textAvailabilityBadge);
        textImageUrlNote = findViewById(R.id.textImageUrlNote);
        textItemName = findViewById(R.id.textItemName);
        textCategory = findViewById(R.id.textCategory);
        textCondition = findViewById(R.id.textCondition);
        textListedDate = findViewById(R.id.textListedDate);
        textDescription = findViewById(R.id.textDescription);

        textOwnerName = findViewById(R.id.textOwnerName);
        textOwnerMeta = findViewById(R.id.textOwnerMeta);
        textOwnerRating = findViewById(R.id.textOwnerRating);
        textOwnerHint = findViewById(R.id.textOwnerHint);

        buttonBorrow = findViewById(R.id.buttonBorrow);
        layoutOwnerActions = findViewById(R.id.layoutOwnerActions);
        buttonToggleAvailability = findViewById(R.id.buttonToggleAvailability);
        buttonEdit = findViewById(R.id.buttonEdit);
        buttonDelete = findViewById(R.id.buttonDelete);

        findViewById(R.id.buttonBack).setOnClickListener(v -> finish());
        findViewById(R.id.buttonRetry).setOnClickListener(v -> loadItem());

        buttonBorrow.setOnClickListener(v -> onBorrowClicked());
        buttonEdit.setOnClickListener(v -> onEditClicked());
        buttonToggleAvailability.setOnClickListener(v -> onToggleAvailabilityClicked());
        buttonDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repository != null) {
            loadItem();
        }
    }

    private void loadItem() {
        if (itemId == null || itemId.trim().isEmpty()) {
            showError(getString(R.string.item_not_found), false);
            return;
        }
        progressBar.setVisibility(View.VISIBLE);
        layoutError.setVisibility(View.GONE);
        scrollContent.setVisibility(View.GONE);
        layoutActions.setVisibility(View.GONE);

        repository.getItemById(itemId, new ItemRepository.ItemCallback() {
            @Override
            public void onSuccess(Item item) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                currentItem = item;
                progressBar.setVisibility(View.GONE);
                bindItem(item);
                loadOwner(item.getOwnerId());
            }

            @Override
            public void onNotFound() {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showError(getString(R.string.item_not_found), false);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showError(getString(R.string.error_loading_item, message), true);
            }
        });
    }

    private void bindItem(Item item) {
        String name = ItemConstants.safeText(item.getName());
        String category = ItemConstants.safeText(item.getCategory());
        String condition = ItemConstants.safeText(item.getCondition());
        String description = ItemConstants.safeText(item.getDescription());
        String imageUrl = ItemConstants.safeText(item.getImageUrl());

        ItemConstants.bindCategoryPlaceholder(this, imageHero, category);
        textImageUrlNote.setVisibility(imageUrl.isEmpty() ? View.GONE : View.VISIBLE);

        boolean available = ItemConstants.isAvailable(item);
        textAvailabilityBadge.setText(available ? R.string.status_available : R.string.status_unavailable);
        textAvailabilityBadge.setBackgroundResource(
                available ? R.drawable.bg_badge_available : R.drawable.bg_badge_unavailable);
        textAvailabilityBadge.setTextColor(ContextCompat.getColor(
                this, available ? R.color.status_available_text : R.color.status_unavailable_text));

        textItemName.setText(name);
        textCategory.setText(category.isEmpty() ? getString(R.string.category_other) : category);
        if (condition.isEmpty()) {
            textCondition.setVisibility(View.GONE);
        } else {
            textCondition.setVisibility(View.VISIBLE);
            textCondition.setText(condition);
        }
        textListedDate.setText(getString(R.string.label_listed_on, ItemConstants.formatDate(item.getCreatedAt())));
        textDescription.setText(description);

        boolean isOwner = ItemConstants.isOwner(item, currentUserId);
        if (isOwner) {
            textOwnerHint.setVisibility(View.VISIBLE);
            buttonBorrow.setVisibility(View.GONE);
            layoutOwnerActions.setVisibility(View.VISIBLE);
            buttonToggleAvailability.setText(
                    available ? R.string.action_mark_unavailable : R.string.action_mark_available);
        } else {
            textOwnerHint.setVisibility(View.GONE);
            layoutOwnerActions.setVisibility(View.GONE);
            buttonBorrow.setVisibility(View.VISIBLE);
            buttonBorrow.setEnabled(available);
            buttonBorrow.setText(available
                    ? R.string.action_borrow_item
                    : R.string.action_currently_unavailable);
        }

        scrollContent.setVisibility(View.VISIBLE);
        layoutActions.setVisibility(View.VISIBLE);
    }

    private void loadOwner(String ownerId) {
        textOwnerName.setText(R.string.label_owner_loading);
        textOwnerMeta.setText("");
        textOwnerRating.setVisibility(View.GONE);

        repository.getOwnerById(ownerId, new ItemRepository.UserCallback() {
            @Override
            public void onSuccess(User owner) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                String name = ItemConstants.safeText(owner.getFullName());
                if (name.isEmpty()) {
                    name = getString(R.string.label_owner_unknown);
                }
                boolean isSelf = currentUserId.equals(ownerId);
                textOwnerName.setText(isSelf ? getString(R.string.label_owner_you, name) : name);

                String dept = ItemConstants.safeText(owner.getDepartment());
                String role = ItemConstants.safeText(owner.getRole());
                if (!dept.isEmpty() && !role.isEmpty()) {
                    textOwnerMeta.setText(dept + " • " + role);
                } else if (!dept.isEmpty()) {
                    textOwnerMeta.setText(dept);
                } else {
                    textOwnerMeta.setText(role);
                }

                if (owner.getAverageRating() > 0) {
                    textOwnerRating.setVisibility(View.VISIBLE);
                    textOwnerRating.setText(String.format(
                            Locale.getDefault(),
                            getString(R.string.label_rating_format),
                            owner.getAverageRating()));
                    textOwnerRating.setTextColor(ContextCompat.getColor(
                            ItemDetailsActivity.this, R.color.star_gold));
                } else {
                    textOwnerRating.setVisibility(View.VISIBLE);
                    textOwnerRating.setText(R.string.label_no_ratings);
                    textOwnerRating.setTextColor(ContextCompat.getColor(
                            ItemDetailsActivity.this, R.color.text_secondary));
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                textOwnerName.setText(R.string.label_owner_unknown);
                textOwnerMeta.setText("");
                textOwnerRating.setVisibility(View.GONE);
            }
        });
    }

    private void onBorrowClicked() {
        if (currentItem == null || !ItemConstants.isAvailable(currentItem)) {
            return;
        }
        if (ItemConstants.isOwner(currentItem, currentUserId)) {
            Toast.makeText(this, R.string.owner_manage_hint, Toast.LENGTH_SHORT).show();
            return;
        }
        // TODO (Yasin): Replace the Toast below with launching BorrowRequestActivity:
        // Intent intent = new Intent(this, BorrowRequestActivity.class);
        // intent.putExtra(ItemConstants.EXTRA_ITEM_ID, currentItem.getItemId());
        // intent.putExtra(ItemConstants.EXTRA_ITEM_NAME, currentItem.getName());
        // intent.putExtra(ItemConstants.EXTRA_OWNER_ID, currentItem.getOwnerId());
        // startActivity(intent);
        Toast.makeText(
                this,
                getString(R.string.borrow_screen_soon, ItemConstants.safeText(currentItem.getName())),
                Toast.LENGTH_LONG
        ).show();
    }

    private void onEditClicked() {
        if (currentItem == null) {
            return;
        }
        if (!ItemConstants.isOwner(currentItem, currentUserId)) {
            Toast.makeText(this, R.string.error_not_owner, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, AddItemActivity.class);
        intent.putExtra(ItemConstants.EXTRA_ITEM_ID, currentItem.getItemId());
        startActivity(intent);
    }

    private void onToggleAvailabilityClicked() {
        if (currentItem == null) {
            return;
        }
        if (!ItemConstants.isOwner(currentItem, currentUserId)) {
            Toast.makeText(this, R.string.error_not_owner, Toast.LENGTH_SHORT).show();
            return;
        }
        String nextStatus = ItemConstants.isAvailable(currentItem)
                ? ItemConstants.AVAILABILITY_UNAVAILABLE
                : ItemConstants.AVAILABILITY_AVAILABLE;

        setOwnerButtonsEnabled(false);
        repository.updateAvailability(currentItem.getItemId(), nextStatus, new ItemRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                currentItem.setAvailability(nextStatus);
                bindItem(currentItem);
                setOwnerButtonsEnabled(true);
                Toast.makeText(
                        ItemDetailsActivity.this,
                        getString(R.string.item_availability_updated, nextStatus),
                        Toast.LENGTH_SHORT
                ).show();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setOwnerButtonsEnabled(true);
                Toast.makeText(
                        ItemDetailsActivity.this,
                        getString(R.string.error_update_availability, message),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void confirmDelete() {
        if (currentItem == null) {
            return;
        }
        if (!ItemConstants.isOwner(currentItem, currentUserId)) {
            Toast.makeText(this, R.string.error_not_owner, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, ItemConstants.safeText(currentItem.getName())))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> deleteItem())
                .show();
    }

    private void deleteItem() {
        setOwnerButtonsEnabled(false);
        repository.deleteItem(currentItem.getItemId(), new ItemRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(ItemDetailsActivity.this, R.string.item_deleted_success, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setOwnerButtonsEnabled(true);
                Toast.makeText(
                        ItemDetailsActivity.this,
                        getString(R.string.error_delete_item, message),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void setOwnerButtonsEnabled(boolean enabled) {
        buttonEdit.setEnabled(enabled);
        buttonToggleAvailability.setEnabled(enabled);
        buttonDelete.setEnabled(enabled);
    }

    private void showError(String message, boolean allowRetry) {
        progressBar.setVisibility(View.GONE);
        scrollContent.setVisibility(View.GONE);
        layoutActions.setVisibility(View.GONE);
        layoutError.setVisibility(View.VISIBLE);
        textError.setText(message);
        findViewById(R.id.buttonRetry).setVisibility(allowRetry ? View.VISIBLE : View.GONE);
    }
}
