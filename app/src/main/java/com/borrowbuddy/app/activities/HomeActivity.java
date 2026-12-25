package com.borrowbuddy.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.adapters.ItemAdapter;
import com.borrowbuddy.app.models.Item;
import com.borrowbuddy.app.models.User;
import com.borrowbuddy.app.repositories.ItemRepository;
import com.borrowbuddy.app.utils.BottomNavHelper;
import com.borrowbuddy.app.utils.ItemConstants;
import com.borrowbuddy.app.utils.Navigation;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;

/** Home screen showing greeting, quick actions, and recently added available items. */
public class HomeActivity extends AppCompatActivity {

    private static final int RECENT_ITEMS_LIMIT = 10;

    private ItemRepository repository;
    private ItemAdapter adapter;
    private String currentUserId;

    private TextView textWelcome;
    private View progressBar;
    private View layoutEmpty;
    private View layoutError;
    private TextView textError;
    private RecyclerView recyclerRecentItems;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        applyTopAndSideInsets(findViewById(R.id.homeHeader));

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Navigation.openAsNewStart(this, LoginActivity.class);
            return;
        }
        currentUserId = user.getUid();
        repository = new ItemRepository();

        textWelcome = findViewById(R.id.textWelcome);
        progressBar = findViewById(R.id.progressBar);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutError = findViewById(R.id.layoutError);
        textError = findViewById(R.id.textError);
        recyclerRecentItems = findViewById(R.id.recyclerRecentItems);

        adapter = new ItemAdapter(currentUserId, this::openItemDetails);
        recyclerRecentItems.setLayoutManager(new LinearLayoutManager(this));
        recyclerRecentItems.setAdapter(adapter);

        findViewById(R.id.buttonLogout).setOnClickListener(v -> logout());
        findViewById(R.id.buttonAddItem).setOnClickListener(v -> openAddItem());
        findViewById(R.id.buttonEmptyAdd).setOnClickListener(v -> openAddItem());
        findViewById(R.id.buttonMyListings).setOnClickListener(v -> openMyListings());
        findViewById(R.id.textSeeAll).setOnClickListener(v -> openBrowse());
        findViewById(R.id.buttonRetry).setOnClickListener(v -> loadRecentItems());

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        BottomNavHelper.setup(this, bottomNav, R.id.nav_home);

        loadUserGreeting();
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        if (bottomNav != null && bottomNav.getSelectedItemId() != R.id.nav_home) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
        if (repository != null && currentUserId != null) {
            loadRecentItems();
        }
    }

    private void loadUserGreeting() {
        repository.getOwnerById(currentUserId, new ItemRepository.UserCallback() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                String name = ItemConstants.safeText(user.getFullName());
                textWelcome.setText(name.isEmpty()
                        ? getString(R.string.home_greeting_default)
                        : getString(R.string.home_welcome, name));
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                textWelcome.setText(R.string.home_greeting_default);
            }
        });
    }

    private void loadRecentItems() {
        boolean hasExistingData = adapter.getItemCount() > 0;
        if (!hasExistingData) {
            showLoading();
        }
        repository.getRecentAvailableItems(RECENT_ITEMS_LIMIT, new ItemRepository.ItemsCallback() {
            @Override
            public void onSuccess(List<Item> items) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                layoutError.setVisibility(View.GONE);
                if (items.isEmpty()) {
                    adapter.setItems(items);
                    recyclerRecentItems.setVisibility(View.GONE);
                    layoutEmpty.setVisibility(View.VISIBLE);
                } else {
                    layoutEmpty.setVisibility(View.GONE);
                    recyclerRecentItems.setVisibility(View.VISIBLE);
                    adapter.setItems(items);
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                if (hasExistingData) {
                    Toast.makeText(
                            HomeActivity.this,
                            getString(R.string.error_loading_items, message),
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
                recyclerRecentItems.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.GONE);
                layoutError.setVisibility(View.VISIBLE);
                textError.setText(getString(R.string.error_loading_items, message));
            }
        });
    }

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
        recyclerRecentItems.setVisibility(View.GONE);
    }

    private void openItemDetails(Item item) {
        if (item == null || item.getItemId() == null) {
            return;
        }
        Intent intent = new Intent(this, ItemDetailsActivity.class);
        intent.putExtra(ItemConstants.EXTRA_ITEM_ID, item.getItemId());
        startActivity(intent);
    }

    private void openAddItem() {
        startActivity(new Intent(this, AddItemActivity.class));
    }

    private void openMyListings() {
        startActivity(new Intent(this, MyListingsActivity.class));
    }

    private void openBrowse() {
        Intent intent = new Intent(this, BrowseItemsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        overridePendingTransition(0, 0);
    }

    private void logout() {
        // Kept here until Mariam moves Logout into the Profile screen.
        FirebaseAuth.getInstance().signOut();
        Navigation.openAsNewStart(this, LoginActivity.class);
    }

    private void applyTopAndSideInsets(View header) {
        final int left = header.getPaddingLeft();
        final int top = header.getPaddingTop();
        final int right = header.getPaddingRight();
        final int bottom = header.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(header, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom);
            return windowInsets;
        });
    }
}
