package com.borrowbuddy.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.models.Item;
import com.borrowbuddy.app.repositories.ItemRepository;
import com.borrowbuddy.app.utils.ItemConstants;
import com.borrowbuddy.app.utils.Navigation;
import com.borrowbuddy.app.utils.ScreenInsets;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

/**
 * Creates a new item listing, or edits an existing item when launched with EXTRA_ITEM_ID.
 * Enforces ownership in edit mode so users cannot edit another student's items.
 */
public class AddItemActivity extends AppCompatActivity {

    private ItemRepository repository;
    private String currentUserId;
    private String editingItemId;
    private boolean isEditMode;

    private TextView textScreenTitle;
    private View progressLoadingItem;
    private View scrollForm;
    private ImageView imagePreview;
    private TextView textPreviewCategory;

    private TextInputLayout layoutName;
    private TextInputLayout layoutDescription;
    private TextInputLayout layoutCategory;
    private TextInputLayout layoutCondition;
    private TextInputLayout layoutImageUrl;

    private TextInputEditText editName;
    private TextInputEditText editDescription;
    private MaterialAutoCompleteTextView dropdownCategory;
    private MaterialAutoCompleteTextView dropdownCondition;
    private TextInputEditText editImageUrl;

    private View cardAvailability;
    private MaterialSwitch switchAvailable;
    private View progressSave;
    private MaterialButton buttonSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_item);
        ScreenInsets.apply(findViewById(R.id.addItemRoot));

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Navigation.openAsNewStart(this, LoginActivity.class);
            return;
        }
        currentUserId = user.getUid();
        repository = new ItemRepository();

        editingItemId = getIntent().getStringExtra(ItemConstants.EXTRA_ITEM_ID);
        isEditMode = editingItemId != null && !editingItemId.trim().isEmpty();

        textScreenTitle = findViewById(R.id.textScreenTitle);
        progressLoadingItem = findViewById(R.id.progressLoadingItem);
        scrollForm = findViewById(R.id.scrollForm);
        imagePreview = findViewById(R.id.imagePreview);
        textPreviewCategory = findViewById(R.id.textPreviewCategory);

        layoutName = findViewById(R.id.layoutName);
        layoutDescription = findViewById(R.id.layoutDescription);
        layoutCategory = findViewById(R.id.layoutCategory);
        layoutCondition = findViewById(R.id.layoutCondition);
        layoutImageUrl = findViewById(R.id.layoutImageUrl);

        editName = findViewById(R.id.editName);
        editDescription = findViewById(R.id.editDescription);
        dropdownCategory = findViewById(R.id.dropdownCategory);
        dropdownCondition = findViewById(R.id.dropdownCondition);
        editImageUrl = findViewById(R.id.editImageUrl);

        cardAvailability = findViewById(R.id.cardAvailability);
        switchAvailable = findViewById(R.id.switchAvailable);
        progressSave = findViewById(R.id.progressSave);
        buttonSave = findViewById(R.id.buttonSave);

        findViewById(R.id.buttonBack).setOnClickListener(v -> finish());
        buttonSave.setOnClickListener(v -> validateAndSave());

        setupDropdowns();

        if (isEditMode) {
            textScreenTitle.setText(R.string.edit_item_title);
            buttonSave.setText(R.string.action_save_changes);
            cardAvailability.setVisibility(View.VISIBLE);
            loadExistingItem();
        } else {
            textScreenTitle.setText(R.string.add_item_title);
            buttonSave.setText(R.string.action_publish_item);
            cardAvailability.setVisibility(View.GONE);
            dropdownCategory.setText(ItemConstants.CATEGORIES[0], false);
            dropdownCondition.setText(ItemConstants.CONDITIONS[2], false);
            updatePreview(ItemConstants.CATEGORIES[0]);
        }
    }

    private void setupDropdowns() {
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                ItemConstants.CATEGORIES
        );
        dropdownCategory.setAdapter(categoryAdapter);
        dropdownCategory.setOnItemClickListener((parent, view, position, id) -> {
            String selected = ItemConstants.CATEGORIES[position];
            layoutCategory.setError(null);
            updatePreview(selected);
        });

        ArrayAdapter<String> conditionAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                ItemConstants.CONDITIONS
        );
        dropdownCondition.setAdapter(conditionAdapter);
        dropdownCondition.setOnItemClickListener((parent, view, position, id) ->
                layoutCondition.setError(null));
    }

    private void updatePreview(String category) {
        String label = ItemConstants.safeText(category);
        if (label.isEmpty()) {
            label = ItemConstants.CATEGORY_OTHER;
        }
        textPreviewCategory.setText(label);
        ItemConstants.bindCategoryPlaceholder(this, imagePreview, label);
    }

    private void loadExistingItem() {
        progressLoadingItem.setVisibility(View.VISIBLE);
        scrollForm.setVisibility(View.GONE);

        repository.getItemById(editingItemId, new ItemRepository.ItemCallback() {
            @Override
            public void onSuccess(Item item) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (!ItemConstants.isOwner(item, currentUserId)) {
                    Toast.makeText(AddItemActivity.this, R.string.error_not_owner, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                populateForm(item);
                progressLoadingItem.setVisibility(View.GONE);
                scrollForm.setVisibility(View.VISIBLE);
            }

            @Override
            public void onNotFound() {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(AddItemActivity.this, R.string.item_not_found, Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Toast.makeText(
                        AddItemActivity.this,
                        getString(R.string.error_loading_item, message),
                        Toast.LENGTH_LONG
                ).show();
                finish();
            }
        });
    }

    private void populateForm(Item item) {
        editName.setText(ItemConstants.safeText(item.getName()));
        editDescription.setText(ItemConstants.safeText(item.getDescription()));

        String category = ItemConstants.safeText(item.getCategory());
        if (category.isEmpty()) {
            category = ItemConstants.CATEGORY_OTHER;
        }
        dropdownCategory.setText(category, false);
        updatePreview(category);

        String condition = ItemConstants.safeText(item.getCondition());
        if (condition.isEmpty()) {
            condition = ItemConstants.CONDITIONS[2];
        }
        dropdownCondition.setText(condition, false);

        editImageUrl.setText(ItemConstants.safeText(item.getImageUrl()));
        switchAvailable.setChecked(ItemConstants.isAvailable(item));
    }

    private void validateAndSave() {
        layoutName.setError(null);
        layoutDescription.setError(null);
        layoutCategory.setError(null);
        layoutCondition.setError(null);
        layoutImageUrl.setError(null);

        String name = getText(editName);
        String description = getText(editDescription);
        String category = dropdownCategory.getText() == null ? "" : dropdownCategory.getText().toString().trim();
        String condition = dropdownCondition.getText() == null ? "" : dropdownCondition.getText().toString().trim();
        String imageUrl = getText(editImageUrl);

        boolean valid = true;
        if (name.isEmpty()) {
            layoutName.setError(getString(R.string.error_required));
            valid = false;
        } else if (name.length() < 2) {
            layoutName.setError(getString(R.string.error_item_name_short));
            valid = false;
        }

        if (description.isEmpty()) {
            layoutDescription.setError(getString(R.string.error_required));
            valid = false;
        } else if (description.length() < 5) {
            layoutDescription.setError(getString(R.string.error_item_desc_short));
            valid = false;
        }

        if (category.isEmpty()) {
            layoutCategory.setError(getString(R.string.error_required));
            valid = false;
        }

        if (condition.isEmpty()) {
            layoutCondition.setError(getString(R.string.error_required));
            valid = false;
        }

        if (!imageUrl.isEmpty() && !isValidHttpUrl(imageUrl)) {
            layoutImageUrl.setError(getString(R.string.error_item_url_invalid));
            valid = false;
        }

        if (!valid) {
            return;
        }

        setSaving(true);
        if (isEditMode) {
            String availability = switchAvailable.isChecked()
                    ? ItemConstants.AVAILABILITY_AVAILABLE
                    : ItemConstants.AVAILABILITY_UNAVAILABLE;
            repository.updateItem(
                    editingItemId,
                    name,
                    description,
                    category,
                    condition,
                    imageUrl,
                    availability,
                    new ItemRepository.ActionCallback() {
                        @Override
                        public void onSuccess() {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            Toast.makeText(AddItemActivity.this, R.string.item_updated_success, Toast.LENGTH_SHORT).show();
                            finish();
                        }

                        @Override
                        public void onError(String message) {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            setSaving(false);
                            Toast.makeText(
                                    AddItemActivity.this,
                                    getString(R.string.error_save_item, message),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
            );
        } else {
            Item newItem = new Item();
            newItem.setName(name);
            newItem.setDescription(description);
            newItem.setCategory(category);
            newItem.setCondition(condition);
            newItem.setImageUrl(imageUrl);
            newItem.setAvailability(ItemConstants.AVAILABILITY_AVAILABLE);
            newItem.setOwnerId(currentUserId);
            newItem.setCreatedAt(System.currentTimeMillis());

            repository.addItem(newItem, new ItemRepository.CreateItemCallback() {
                @Override
                public void onSuccess(String itemId) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(AddItemActivity.this, R.string.item_added_success, Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(AddItemActivity.this, MyListingsActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                    finish();
                }

                @Override
                public void onError(String message) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    setSaving(false);
                    Toast.makeText(
                            AddItemActivity.this,
                            getString(R.string.error_save_item, message),
                            Toast.LENGTH_LONG
                    ).show();
                }
            });
        }
    }

    private void setSaving(boolean saving) {
        progressSave.setVisibility(saving ? View.VISIBLE : View.GONE);
        buttonSave.setEnabled(!saving);
        editName.setEnabled(!saving);
        editDescription.setEnabled(!saving);
        dropdownCategory.setEnabled(!saving);
        dropdownCondition.setEnabled(!saving);
        editImageUrl.setEnabled(!saving);
        switchAvailable.setEnabled(!saving);
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private boolean isValidHttpUrl(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        boolean hasScheme = lower.startsWith("http://") || lower.startsWith("https://");
        return hasScheme && Patterns.WEB_URL.matcher(url).matches();
    }
}
