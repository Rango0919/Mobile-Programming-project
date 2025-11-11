package com.larrymwanamwale.ledger.data;

import android.content.Context;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.larrymwanamwale.ledger.model.MonthRecord;

import java.util.HashMap;
import java.util.Map;

public class MonthRepository {
    private static final String TAG = "MonthRepository";
    private static final String COLLECTION_MONTHS = "months";
    private final FirebaseFirestore db;
    private final Context context;

    public MonthRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = FirebaseFirestore.getInstance();
    }

    public void save(MonthRecord record) {
        if (record == null || record.getMonthKey() == null) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Log.e(TAG, "Cannot save: no authenticated user");
            return;
        }
        
        Map<String, Object> data = new HashMap<>();
        data.put("monthKey", record.getMonthKey());
        data.put("income", record.getIncome());
        data.put("debt", record.getDebt());
        data.put("savings", record.getSavings());
        data.put("bills", record.getBills());
        data.put("lifestyle", record.getLifestyle());
        
        db.collection(COLLECTION_MONTHS)
            .document(user.getUid())
            .collection("records")
            .document(record.getMonthKey())
            .set(data)
            .addOnSuccessListener(aVoid -> Log.d(TAG, "Month saved: " + record.getMonthKey()))
            .addOnFailureListener(e -> Log.e(TAG, "Error saving month", e));
    }

    public void load(String monthKey, LoadCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Log.e(TAG, "Cannot load: no authenticated user");
            if (callback != null) callback.onLoaded(null);
            return;
        }
        
        db.collection(COLLECTION_MONTHS)
            .document(user.getUid())
            .collection("records")
            .document(monthKey)
            .get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    MonthRecord record = doc.toObject(MonthRecord.class);
                    Log.d(TAG, "Month loaded: " + monthKey);
                    if (callback != null) callback.onLoaded(record);
                } else {
                    Log.d(TAG, "Month not found: " + monthKey);
                    if (callback != null) callback.onLoaded(null);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error loading month", e);
                if (callback != null) callback.onLoaded(null);
            });
    }
    
    public interface LoadCallback {
        void onLoaded(MonthRecord record);
    }
}
