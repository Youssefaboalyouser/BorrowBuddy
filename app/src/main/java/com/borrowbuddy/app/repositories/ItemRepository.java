package com.borrowbuddy.app.repositories;

import com.borrowbuddy.app.models.Item;
import com.borrowbuddy.app.models.User;
import com.borrowbuddy.app.utils.Constants;
import com.borrowbuddy.app.utils.ItemConstants;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Firestore repository for items and listings (Activity -> Repository -> Firestore).
 *
 * Queries intentionally avoid combining whereEqualTo + orderBy so no manual Firestore
 * composite index is required; results are sorted by createdAt descending in memory.
 */
public class ItemRepository {

    public interface ItemsCallback {
        void onSuccess(List<Item> items);

        void onError(String message);
    }

    public interface ItemCallback {
        void onSuccess(Item item);

        void onNotFound();

        void onError(String message);
    }

    public interface UserCallback {
        void onSuccess(User user);

        void onError(String message);
    }

    public interface CreateItemCallback {
        void onSuccess(String itemId);

        void onError(String message);
    }

    public interface ActionCallback {
        void onSuccess();

        void onError(String message);
    }

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    public ItemRepository() {
        this.db = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }

    public String getCurrentUserId() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getUid();
    }

    public void getAvailableItems(ItemsCallback callback) {
        db.collection(Constants.ITEMS)
                .whereEqualTo("availability", ItemConstants.AVAILABILITY_AVAILABLE)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Item> items = toSortedItemList(snapshot.getDocuments());
                    callback.onSuccess(items);
                })
                .addOnFailureListener(error -> callback.onError(errorMessage(error)));
    }

    public void getRecentAvailableItems(int limit, ItemsCallback callback) {
        getAvailableItems(new ItemsCallback() {
            @Override
            public void onSuccess(List<Item> items) {
                if (limit > 0 && items.size() > limit) {
                    callback.onSuccess(new ArrayList<>(items.subList(0, limit)));
                } else {
                    callback.onSuccess(items);
                }
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void getMyItems(String ownerId, ItemsCallback callback) {
        if (ownerId == null || ownerId.isEmpty()) {
            callback.onError("Not signed in");
            return;
        }
        db.collection(Constants.ITEMS)
                .whereEqualTo("ownerId", ownerId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Item> items = toSortedItemList(snapshot.getDocuments());
                    callback.onSuccess(items);
                })
                .addOnFailureListener(error -> callback.onError(errorMessage(error)));
    }

    public void getItemById(String itemId, ItemCallback callback) {
        if (itemId == null || itemId.trim().isEmpty()) {
            callback.onNotFound();
            return;
        }
        db.collection(Constants.ITEMS)
                .document(itemId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot == null || !snapshot.exists()) {
                        callback.onNotFound();
                        return;
                    }
                    Item item = snapshot.toObject(Item.class);
                    if (item == null) {
                        callback.onNotFound();
                        return;
                    }
                    callback.onSuccess(item);
                })
                .addOnFailureListener(error -> callback.onError(errorMessage(error)));
    }

    public void getOwnerById(String ownerId, UserCallback callback) {
        if (ownerId == null || ownerId.trim().isEmpty()) {
            callback.onError("Owner not specified");
            return;
        }
        db.collection(Constants.USERS)
                .document(ownerId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot == null || !snapshot.exists()) {
                        callback.onError("Owner profile not found");
                        return;
                    }
                    User user = snapshot.toObject(User.class);
                    if (user == null) {
                        callback.onError("Owner profile could not be read");
                        return;
                    }
                    callback.onSuccess(user);
                })
                .addOnFailureListener(error -> callback.onError(errorMessage(error)));
    }

    /** Creates a new item owned by the currently signed-in user. */
    public void addItem(Item item, CreateItemCallback callback) {
        String currentUid = getCurrentUserId();
        if (currentUid == null) {
            callback.onError("Not signed in");
            return;
        }
        // Always enforce ownerId, non-null string fields, and createdAt from trusted local state.
        item.setItemId(null);
        item.setName(ItemConstants.safeText(item.getName()));
        item.setDescription(ItemConstants.safeText(item.getDescription()));
        item.setCategory(ItemConstants.safeText(item.getCategory()));
        item.setCondition(ItemConstants.safeText(item.getCondition()));
        item.setImageUrl(ItemConstants.safeText(item.getImageUrl()));
        item.setOwnerId(currentUid);
        if (item.getAvailability() == null || item.getAvailability().trim().isEmpty()) {
            item.setAvailability(ItemConstants.AVAILABILITY_AVAILABLE);
        }
        item.setCreatedAt(System.currentTimeMillis());

        db.collection(Constants.ITEMS)
                .add(item)
                .addOnSuccessListener(docRef -> callback.onSuccess(docRef.getId()))
                .addOnFailureListener(error -> callback.onError(errorMessage(error)));
    }

    /** Updates an existing item only if it belongs to the currently signed-in user. */
    public void updateItem(
            String itemId,
            String name,
            String description,
            String category,
            String condition,
            String imageUrl,
            String availability,
            ActionCallback callback
    ) {
        String currentUid = getCurrentUserId();
        if (currentUid == null) {
            callback.onError("Not signed in");
            return;
        }
        if (itemId == null || itemId.trim().isEmpty()) {
            callback.onError("Invalid item");
            return;
        }
        verifyOwnership(itemId, currentUid, () -> {
            Map<String, Object> updates = new HashMap<>();
            updates.put("name", ItemConstants.safeText(name));
            updates.put("description", ItemConstants.safeText(description));
            updates.put("category", ItemConstants.safeText(category));
            updates.put("condition", ItemConstants.safeText(condition));
            updates.put("imageUrl", ItemConstants.safeText(imageUrl));
            updates.put("availability", availability);

            db.collection(Constants.ITEMS)
                    .document(itemId)
                    .update(updates)
                    .addOnSuccessListener(unused -> callback.onSuccess())
                    .addOnFailureListener(error -> callback.onError(errorMessage(error)));
        }, callback);
    }

    /** Updates availability (AVAILABLE / UNAVAILABLE) only for the item's owner. */
    public void updateAvailability(String itemId, String availability, ActionCallback callback) {
        String currentUid = getCurrentUserId();
        if (currentUid == null) {
            callback.onError("Not signed in");
            return;
        }
        if (itemId == null || itemId.trim().isEmpty()) {
            callback.onError("Invalid item");
            return;
        }
        verifyOwnership(itemId, currentUid, () ->
                db.collection(Constants.ITEMS)
                        .document(itemId)
                        .update("availability", availability)
                        .addOnSuccessListener(unused -> callback.onSuccess())
                        .addOnFailureListener(error -> callback.onError(errorMessage(error))),
                callback);
    }

    /** Deletes an item only if it belongs to the currently signed-in user. */
    public void deleteItem(String itemId, ActionCallback callback) {
        String currentUid = getCurrentUserId();
        if (currentUid == null) {
            callback.onError("Not signed in");
            return;
        }
        if (itemId == null || itemId.trim().isEmpty()) {
            callback.onError("Invalid item");
            return;
        }
        verifyOwnership(itemId, currentUid, () ->
                db.collection(Constants.ITEMS)
                        .document(itemId)
                        .delete()
                        .addOnSuccessListener(unused -> callback.onSuccess())
                        .addOnFailureListener(error -> callback.onError(errorMessage(error))),
                callback);
    }

    /** Filters an already-loaded item list by search query and category. */
    public static List<Item> filterItems(List<Item> source, String query, String selectedCategory) {
        List<Item> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        boolean matchAllCategories = selectedCategory == null
                || selectedCategory.trim().isEmpty()
                || ItemConstants.CATEGORY_ALL.equalsIgnoreCase(selectedCategory.trim());

        for (Item item : source) {
            if (item == null) {
                continue;
            }
            if (!matchAllCategories) {
                String itemCategory = ItemConstants.safeText(item.getCategory());
                if (!itemCategory.equalsIgnoreCase(selectedCategory.trim())) {
                    continue;
                }
            }
            if (!normalizedQuery.isEmpty()) {
                String name = ItemConstants.safeText(item.getName()).toLowerCase(Locale.ROOT);
                String desc = ItemConstants.safeText(item.getDescription()).toLowerCase(Locale.ROOT);
                String cat = ItemConstants.safeText(item.getCategory()).toLowerCase(Locale.ROOT);
                String cond = ItemConstants.safeText(item.getCondition()).toLowerCase(Locale.ROOT);
                if (!name.contains(normalizedQuery)
                        && !desc.contains(normalizedQuery)
                        && !cat.contains(normalizedQuery)
                        && !cond.contains(normalizedQuery)) {
                    continue;
                }
            }
            result.add(item);
        }
        return result;
    }

    private void verifyOwnership(String itemId, String currentUid, Runnable onVerified, ActionCallback callback) {
        db.collection(Constants.ITEMS)
                .document(itemId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot == null || !snapshot.exists()) {
                        callback.onError("Item not found");
                        return;
                    }
                    String ownerId = snapshot.getString("ownerId");
                    if (!currentUid.equals(ownerId)) {
                        callback.onError("You can only edit or delete your own items");
                        return;
                    }
                    onVerified.run();
                })
                .addOnFailureListener(error -> callback.onError(errorMessage(error)));
    }

    private List<Item> toSortedItemList(List<DocumentSnapshot> documents) {
        List<Item> items = new ArrayList<>();
        if (documents != null) {
            for (DocumentSnapshot doc : documents) {
                Item item = doc.toObject(Item.class);
                if (item != null) {
                    items.add(item);
                }
            }
        }
        Collections.sort(items, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
        return items;
    }

    private String errorMessage(Exception error) {
        if (error == null || error.getLocalizedMessage() == null || error.getLocalizedMessage().isEmpty()) {
            return "Unexpected error";
        }
        return error.getLocalizedMessage();
    }
}
