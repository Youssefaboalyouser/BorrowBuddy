package com.borrowbuddy.app.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.adapters.ItemAdapter;
import com.borrowbuddy.app.models.Item;
import com.borrowbuddy.app.repositories.ItemRepository;
import com.borrowbuddy.app.utils.BottomNavHelper;
import com.borrowbuddy.app.utils.ItemConstants;
import com.borrowbuddy.app.utils.Navigation;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

/** Browse screen with live search and fixed-category filtering over available items. */
public class BrowseItemsActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_CATEGORY = "selectedCategory";

    private ItemRepository repository;
    private ItemAdapter adapter;
    private final List<Item> allAvailableItems = new ArrayList<>();
    private boolean hasLoadedOnce;

    private TextInputEditText editSearch;
    private ChipGroup chipGroupCategories;
    private TextView textResultCount;
    private RecyclerView recyclerItems;
    private View progressBar;
    private View layoutEmpty;
    private View layoutError;
    private TextView textError;

    private String selectedCategory = ItemConstants.CATEGORY_ALL;
    private String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_browse_items);
        applyTopAndSideInsets(findViewById(R.id.browseHeader));

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Navigation.openAsNewStart(this, LoginActivity.class);
            return;
        }
        repository = new ItemRepository();

        editSearch = findViewById(R.id.editSearch);
        chipGroupCategories = findViewById(R.id.chipGroupCategories);
        textResultCount = findViewById(R.id.textResultCount);
        recyclerItems = findViewById(R.id.recyclerItems);
        progressBar = findViewById(R.id.progressBar);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutError = findViewById(R.id.layoutError);
        textError = findViewById(R.id.textError);

        adapter = new ItemAdapter(user.getUid(), this::openItemDetails);
        recyclerItems.setLayoutManager(new LinearLayoutManager(this));
        recyclerItems.setAdapter(adapter);

        if (savedInstanceState != null) {
            String restoredCategory = savedInstanceState.getString(STATE_SELECTED_CATEGORY);
            if (restoredCategory != null && !restoredCategory.isEmpty()) {
                selectedCategory = restoredCategory;
            }
        }

        setupCategoryChips();
        setupSearch();

        findViewById(R.id.fabAddItem).setOnClickListener(
                v -> startActivity(new Intent(this, AddItemActivity.class)));
        findViewById(R.id.buttonRetry).setOnClickListener(v -> loadItems());

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        BottomNavHelper.setup(this, bottomNav, R.id.nav_browse);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        if (bottomNav != null && bottomNav.getSelectedItemId() != R.id.nav_browse) {
            bottomNav.setSelectedItemId(R.id.nav_browse);
        }
        if (repository != null) {
            loadItems();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_CATEGORY, selectedCategory);
    }

    private void setupCategoryChips() {
        LayoutInflater inflater = LayoutInflater.from(this);
        chipGroupCategories.removeAllViews();

        for (String category : ItemConstants.FILTER_CATEGORIES) {
            Chip chip = (Chip) inflater.inflate(R.layout.item_category_chip, chipGroupCategories, false);
            chip.setId(View.generateViewId());
            chip.setText(category);
            chip.setTag(category);
            if (selectedCategory.equalsIgnoreCase(category)) {
                chip.setChecked(true);
            }
            chipGroupCategories.addView(chip);
        }

        chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedCategory = ItemConstants.CATEGORY_ALL;
            } else {
                Chip checkedChip = group.findViewById(checkedIds.get(0));
                if (checkedChip != null && checkedChip.getTag() instanceof String) {
                    selectedCategory = (String) checkedChip.getTag();
                }
            }
            applyFilters();
        });
    }

    private void setupSearch() {
        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        editSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                editSearch.clearFocus();
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(editSearch.getWindowToken(), 0);
                }
                return true;
            }
            return false;
        });
    }

    private void loadItems() {
        if (!hasLoadedOnce) {
            progressBar.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
            layoutError.setVisibility(View.GONE);
            textResultCount.setVisibility(View.GONE);
            recyclerItems.setVisibility(View.GONE);
        }

        repository.getAvailableItems(new ItemRepository.ItemsCallback() {
            @Override
            public void onSuccess(List<Item> items) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                hasLoadedOnce = true;
                progressBar.setVisibility(View.GONE);
                layoutError.setVisibility(View.GONE);
                allAvailableItems.clear();
                allAvailableItems.addAll(items);
                applyFilters();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                progressBar.setVisibility(View.GONE);
                if (hasLoadedOnce) {
                    Toast.makeText(
                            BrowseItemsActivity.this,
                            getString(R.string.error_loading_items, message),
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
                recyclerItems.setVisibility(View.GONE);
                textResultCount.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.GONE);
                layoutError.setVisibility(View.VISIBLE);
                textError.setText(getString(R.string.error_loading_items, message));
            }
        });
    }

    private void applyFilters() {
        if (progressBar.getVisibility() == View.VISIBLE || layoutError.getVisibility() == View.VISIBLE) {
            return;
        }
        List<Item> filtered = ItemRepository.filterItems(allAvailableItems, searchQuery, selectedCategory);
        adapter.setItems(filtered);

        if (filtered.isEmpty()) {
            recyclerItems.setVisibility(View.GONE);
            textResultCount.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            recyclerItems.setVisibility(View.VISIBLE);
            textResultCount.setVisibility(View.VISIBLE);
            int count = filtered.size();
            textResultCount.setText(count == 1
                    ? getString(R.string.browse_count_single)
                    : getString(R.string.browse_count_plural, count));
        }
    }

    private void openItemDetails(Item item) {
        if (item == null || item.getItemId() == null) {
            return;
        }
        Intent intent = new Intent(this, ItemDetailsActivity.class);
        intent.putExtra(ItemConstants.EXTRA_ITEM_ID, item.getItemId());
        startActivity(intent);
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
