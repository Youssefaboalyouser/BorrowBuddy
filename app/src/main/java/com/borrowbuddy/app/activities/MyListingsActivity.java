package com.borrowbuddy.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.adapters.MyListingAdapter;
import com.borrowbuddy.app.models.Item;
import com.borrowbuddy.app.repositories.ItemRepository;
import com.borrowbuddy.app.utils.ItemConstants;
import com.borrowbuddy.app.utils.Navigation;
import com.borrowbuddy.app.utils.ScreenInsets;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;

/** Displays the currently signed-in student's listings with Edit, Hide/Show, and Delete actions. */
public class MyListingsActivity extends AppCompatActivity implements MyListingAdapter.ListingActionListener {

    private ItemRepository repository;
    private MyListingAdapter adapter;
    private String currentUserId;
    private boolean hasLoadedOnce;
    private boolean isActionInProgress;

    private TextView textCount;
    private RecyclerView recyclerMyListings;
    private View progressBar;
    private View layoutEmpty;
    private View layoutError;
    private TextView textError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_listings);
        ScreenInsets.apply(findViewById(R.id.myListingsRoot));

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Navigation.openAsNewStart(this, LoginActivity.class);
            return;
        }
        currentUserId = user.getUid();
        repository = new ItemRepository();

        textCount = findViewById(R.id.textCount);
        recyclerMyListings = findViewById(R.id.recyclerMyListings);
        progressBar = findViewById(R.id.progressBar);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutError = findViewById(R.id.layoutError);
        textError = findViewById(R.id.textError);

        adapter = new MyListingAdapter(this);
        recyclerMyListings.setLayoutManager(new LinearLayoutManager(this));
        recyclerMyListings.setAdapter(adapter);

        findViewById(R.id.buttonBack).setOnClickListener(v -> finish());
        findViewById(R.id.fabAddItem).setOnClickListener(v -> openAddItem());
        findViewById(R.id.buttonEmptyAdd).setOnClickListener(v -> openAddItem());
        findViewById(R.id.buttonRetry).setOnClickListener(v -> loadMyListings());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repository != null && currentUserId != null) {
            loadMyListings();
        }
    }

    private void loadMyListings() {
        if (!hasLoadedOnce) {
            progressBar.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
            layoutError.setVisibility(View.GONE);
            recyclerMyListings.setVisibility(View.GONE);
            textCount.setVisibility(View.GONE);
        }

        repository.getMyItems(currentUserId, new ItemRepository.ItemsCallback() {
            @Override
            public void onSuccess(List<Item> items) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                hasLoadedOnce = true;
                progressBar.setVisibility(View.GONE);
                layoutError.setVisibility(View.GONE);
                if (items.isEmpty()) {
                    adapter.setItems(items);
                    recyclerMyListings.setVisibility(View.GONE);
                    textCount.setVisibility(View.GONE);
                    layoutEmpty.setVisibility(View.VISIBLE);
                } else {
                    layoutEmpty.setVisibility(View.GONE);
                    recyclerMyListings.setVisibility(View.VISIBLE);
                    adapter.setItems(items);
                    textCount.setVisibility(View.VISIBLE);
                    int count = items.size();
                    textCount.setText(count == 1
                            ? getString(R.string.my_listings_count_single)
                            : getString(R.string.my_listings_count_plural, count));
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                if (hasLoadedOnce) {
                    Toast.makeText(
                            MyListingsActivity.this,
                            getString(R.string.error_loading_items, message),
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
                recyclerMyListings.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.GONE);
                textCount.setVisibility(View.GONE);
                layoutError.setVisibility(View.VISIBLE);
                textError.setText(getString(R.string.error_loading_items, message));
            }
        });
    }

    private void openAddItem() {
        startActivity(new Intent(this, AddItemActivity.class));
    }

    @Override
    public void onItemClick(Item item) {
        if (item == null || item.getItemId() == null) {
            return;
        }
        Intent intent = new Intent(this, ItemDetailsActivity.class);
        intent.putExtra(ItemConstants.EXTRA_ITEM_ID, item.getItemId());
        startActivity(intent);
    }

    @Override
    public void onEditClick(Item item) {
        if (item == null || item.getItemId() == null) {
            return;
        }
        if (!ItemConstants.isOwner(item, currentUserId)) {
            Toast.makeText(this, R.string.error_not_owner, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, AddItemActivity.class);
        intent.putExtra(ItemConstants.EXTRA_ITEM_ID, item.getItemId());
        startActivity(intent);
    }

    @Override
    public void onToggleAvailabilityClick(Item item) {
        if (isActionInProgress || item == null || item.getItemId() == null) {
            return;
        }
        if (!ItemConstants.isOwner(item, currentUserId)) {
            Toast.makeText(this, R.string.error_not_owner, Toast.LENGTH_SHORT).show();
            return;
        }
        isActionInProgress = true;
        String nextStatus = ItemConstants.isAvailable(item)
                ? ItemConstants.AVAILABILITY_UNAVAILABLE
                : ItemConstants.AVAILABILITY_AVAILABLE;

        repository.updateAvailability(item.getItemId(), nextStatus, new ItemRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                isActionInProgress = false;
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(
                        MyListingsActivity.this,
                        getString(R.string.item_availability_updated, nextStatus),
                        Toast.LENGTH_SHORT
                ).show();
                loadMyListings();
            }

            @Override
            public void onError(String message) {
                isActionInProgress = false;
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(
                        MyListingsActivity.this,
                        getString(R.string.error_update_availability, message),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    public void onDeleteClick(Item item) {
        if (isActionInProgress || item == null || item.getItemId() == null) {
            return;
        }
        if (!ItemConstants.isOwner(item, currentUserId)) {
            Toast.makeText(this, R.string.error_not_owner, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, ItemConstants.safeText(item.getName())))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> deleteItem(item.getItemId()))
                .show();
    }

    private void deleteItem(String itemId) {
        if (isActionInProgress) {
            return;
        }
        isActionInProgress = true;
        repository.deleteItem(itemId, new ItemRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                isActionInProgress = false;
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(MyListingsActivity.this, R.string.item_deleted_success, Toast.LENGTH_SHORT).show();
                loadMyListings();
            }

            @Override
            public void onError(String message) {
                isActionInProgress = false;
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(
                        MyListingsActivity.this,
                        getString(R.string.error_delete_item, message),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}
