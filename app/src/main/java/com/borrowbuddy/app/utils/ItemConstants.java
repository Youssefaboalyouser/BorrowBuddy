package com.borrowbuddy.app.utils;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.widget.ImageViewCompat;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.models.Item;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Shared constants and visual helpers for Walid's Items & Listings module. */
public final class ItemConstants {

    // Availability values matching the Firestore schema.
    public static final String AVAILABILITY_AVAILABLE = "AVAILABLE";
    public static final String AVAILABILITY_UNAVAILABLE = "UNAVAILABLE";

    // Intent extras (also reused when handing off from Item Details to Yasin's Borrow Request screen).
    public static final String EXTRA_ITEM_ID = "itemId";
    public static final String EXTRA_ITEM_NAME = "itemName";
    public static final String EXTRA_OWNER_ID = "ownerId";

    // Fixed MVP category values stored in Firestore items.category.
    public static final String CATEGORY_ALL = "All";
    public static final String CATEGORY_BOOKS = "Books";
    public static final String CATEGORY_ELECTRONICS = "Electronics";
    public static final String CATEGORY_TOOLS = "Tools & Lab";
    public static final String CATEGORY_SPORTS = "Sports";
    public static final String CATEGORY_ACCESSORIES = "Accessories";
    public static final String CATEGORY_OTHER = "Other";

    public static final String[] CATEGORIES = new String[]{
            CATEGORY_BOOKS,
            CATEGORY_ELECTRONICS,
            CATEGORY_TOOLS,
            CATEGORY_SPORTS,
            CATEGORY_ACCESSORIES,
            CATEGORY_OTHER
    };

    public static final String[] FILTER_CATEGORIES = new String[]{
            CATEGORY_ALL,
            CATEGORY_BOOKS,
            CATEGORY_ELECTRONICS,
            CATEGORY_TOOLS,
            CATEGORY_SPORTS,
            CATEGORY_ACCESSORIES,
            CATEGORY_OTHER
    };

    // Fixed MVP condition values stored in Firestore items.condition.
    public static final String[] CONDITIONS = new String[]{
            "New",
            "Like New",
            "Good",
            "Fair"
    };

    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());

    private ItemConstants() {
    }

    public static boolean isAvailable(Item item) {
        return item != null && AVAILABILITY_AVAILABLE.equalsIgnoreCase(item.getAvailability());
    }

    public static boolean isOwner(Item item, String currentUid) {
        return item != null
                && currentUid != null
                && !currentUid.isEmpty()
                && currentUid.equals(item.getOwnerId());
    }

    public static String formatDate(long millis) {
        if (millis <= 0) {
            return "—";
        }
        synchronized (DATE_FORMAT) {
            return DATE_FORMAT.format(new Date(millis));
        }
    }

    public static String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    @DrawableRes
    public static int getCategoryIconRes(String category) {
        String key = safeText(category);
        if (CATEGORY_BOOKS.equalsIgnoreCase(key)) {
            return R.drawable.ic_cat_books;
        }
        if (CATEGORY_ELECTRONICS.equalsIgnoreCase(key)) {
            return R.drawable.ic_cat_electronics;
        }
        if (CATEGORY_TOOLS.equalsIgnoreCase(key)) {
            return R.drawable.ic_cat_tools;
        }
        if (CATEGORY_SPORTS.equalsIgnoreCase(key)) {
            return R.drawable.ic_cat_sports;
        }
        if (CATEGORY_ACCESSORIES.equalsIgnoreCase(key)) {
            return R.drawable.ic_cat_accessories;
        }
        return R.drawable.ic_cat_other;
    }

    @ColorRes
    public static int getCategoryBgColorRes(String category) {
        String key = safeText(category);
        if (CATEGORY_BOOKS.equalsIgnoreCase(key)) {
            return R.color.cat_books_bg;
        }
        if (CATEGORY_ELECTRONICS.equalsIgnoreCase(key)) {
            return R.color.cat_electronics_bg;
        }
        if (CATEGORY_TOOLS.equalsIgnoreCase(key)) {
            return R.color.cat_tools_bg;
        }
        if (CATEGORY_SPORTS.equalsIgnoreCase(key)) {
            return R.color.cat_sports_bg;
        }
        if (CATEGORY_ACCESSORIES.equalsIgnoreCase(key)) {
            return R.color.cat_accessories_bg;
        }
        return R.color.cat_other_bg;
    }

    @ColorRes
    public static int getCategoryFgColorRes(String category) {
        String key = safeText(category);
        if (CATEGORY_BOOKS.equalsIgnoreCase(key)) {
            return R.color.cat_books_fg;
        }
        if (CATEGORY_ELECTRONICS.equalsIgnoreCase(key)) {
            return R.color.cat_electronics_fg;
        }
        if (CATEGORY_TOOLS.equalsIgnoreCase(key)) {
            return R.color.cat_tools_fg;
        }
        if (CATEGORY_SPORTS.equalsIgnoreCase(key)) {
            return R.color.cat_sports_fg;
        }
        if (CATEGORY_ACCESSORIES.equalsIgnoreCase(key)) {
            return R.color.cat_accessories_fg;
        }
        return R.color.cat_other_fg;
    }

    /** Applies the category icon, foreground tint, and background tint to a placeholder ImageView. */
    public static void bindCategoryPlaceholder(Context context, ImageView imageView, String category) {
        imageView.setImageResource(getCategoryIconRes(category));
        int fg = ContextCompat.getColor(context, getCategoryFgColorRes(category));
        int bg = ContextCompat.getColor(context, getCategoryBgColorRes(category));
        ImageViewCompat.setImageTintList(imageView, ColorStateList.valueOf(fg));
        Drawable background = imageView.getBackground();
        if (background != null) {
            Drawable mutated = DrawableCompat.wrap(background.mutate());
            DrawableCompat.setTint(mutated, bg);
            imageView.setBackground(mutated);
        } else {
            imageView.setBackgroundColor(bg);
        }
    }
}
