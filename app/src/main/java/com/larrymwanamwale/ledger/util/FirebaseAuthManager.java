package com.larrymwanamwale.ledger.util;

import android.content.Context;
import android.text.TextUtils;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

public class FirebaseAuthManager {

    public interface Callback {
        void onSuccess(FirebaseUser user);
        void onError(Exception e);
    }

    public static void signInWithName(Context context, String name, Callback cb) {
        if (TextUtils.isEmpty(name)) {
            if (cb != null) cb.onError(new IllegalArgumentException("Name required"));
            return;
        }
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            // Already signed in, ensure profile is saved
            saveUserProfile(auth.getCurrentUser(), name, cb);
            return;
        }
        Log.d("FirebaseAuthManager", "Starting anonymous sign-in");
        auth.signInAnonymously()
            .addOnCompleteListener((OnCompleteListener<AuthResult>) task -> {
                Log.d("FirebaseAuthManager", "Anonymous sign-in callback received");
                if (task.isSuccessful()) {
                    Log.d("FirebaseAuthManager", "Anonymous sign-in successful");
                    FirebaseUser user = auth.getCurrentUser();
                    saveUserProfile(user, name, cb);
                } else {
                    Log.e("FirebaseAuthManager", "Anonymous sign-in failed", task.getException());
                    if (cb != null) {
                        new Handler(Looper.getMainLooper()).post(() -> cb.onError(task.getException()));
                    }
                }
            });
    }

    private static void saveUserProfile(FirebaseUser user, String name, Callback cb) {
        if (user == null) {
            if (cb != null) cb.onError(new IllegalStateException("No user"));
            return;
        }
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        UserProfileChangeRequest req = new UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build();
        user.updateProfile(req).addOnCompleteListener(upd -> {
            Map<String, Object> data = new HashMap<>();
            data.put("displayName", name);
            data.put("isAnonymous", user.isAnonymous());
            data.put("createdAt", FieldValue.serverTimestamp());
            db.collection("users").document(user.getUid())
                    .set(data)
                    .addOnCompleteListener((Task<Void> t) -> {
                        if (t.isSuccessful()) {
                            if (cb != null) cb.onSuccess(user);
                        } else {
                            if (cb != null) cb.onError(t.getException());
                        }
                    })
                .addOnFailureListener(e -> { if (cb != null) cb.onError(e); });
        });
    }

    public static void signUpWithEmail(String email, String password, String displayName, Callback cb) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password) || TextUtils.isEmpty(displayName)) {
            if (cb != null) cb.onError(new IllegalArgumentException("Email, password and display name are required"));
            return;
        }

        Log.d("FirebaseAuthManager", "Starting email/password sign-up");
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    Log.d("FirebaseAuthManager", "Sign-up callback received");
                    if (!task.isSuccessful()) {
                        Log.e("FirebaseAuthManager", "Sign-up failed", task.getException());
                        if (cb != null) {
                            new Handler(Looper.getMainLooper()).post(() -> cb.onError(task.getException()));
                        }
                        return;
                    }
                    Log.d("FirebaseAuthManager", "Sign-up successful");
                    FirebaseUser user = auth.getCurrentUser();
                    if (user == null) {
                        if (cb != null) cb.onError(new IllegalStateException("No user after sign up"));
                        return;
                    }
                    UserProfileChangeRequest profileUpdates =
                            new UserProfileChangeRequest.Builder().setDisplayName(displayName).build();
                    user.updateProfile(profileUpdates)
                            .addOnCompleteListener(upd -> {
                                if (!upd.isSuccessful()) {
                                    if (cb != null) cb.onError(upd.getException() != null ? upd.getException() : new Exception("Failed to update profile"));
                                    return;
                                }
                                Map<String, Object> userData = new HashMap<>();
                                userData.put("displayName", displayName);
                                userData.put("email", email);
                                userData.put("createdAt", FieldValue.serverTimestamp());
                                firestore.collection("users").document(user.getUid())
                                        .set(userData)
                                        .addOnSuccessListener(ignored -> {
                                            if (cb != null) cb.onSuccess(user);
                                        })
                                        .addOnFailureListener(e -> {
                                            if (cb != null) cb.onError(e);
                                        });
                            })
                            .addOnFailureListener(e -> { if (cb != null) cb.onError(e); });
                })
                .addOnFailureListener(e -> { if (cb != null) cb.onError(e); });
    }

    public static FirebaseUser currentUser() {
        return FirebaseAuth.getInstance().getCurrentUser();
    }

    public static void signOut() {
        FirebaseAuth.getInstance().signOut();
    }

    public static void signInWithEmail(String email, String password, Callback cb) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            if (cb != null) cb.onError(new IllegalArgumentException("Email and password are required"));
            return;
        }
        Log.d("FirebaseAuthManager", "Starting email/password sign-in");
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    Log.d("FirebaseAuthManager", "Sign-in callback received");
                    if (!task.isSuccessful()) {
                        Log.e("FirebaseAuthManager", "Sign-in failed", task.getException());
                        if (cb != null) {
                            new Handler(Looper.getMainLooper()).post(() -> cb.onError(task.getException()));
                        }
                        return;
                    }
                    Log.d("FirebaseAuthManager", "Sign-in successful");
                    FirebaseUser user = auth.getCurrentUser();
                    if (user == null) {
                        if (cb != null) cb.onError(new IllegalStateException("No user after sign in"));
                        return;
                    }
                    if (user.getDisplayName() != null && !user.getDisplayName().trim().isEmpty()) {
                        if (cb != null) cb.onSuccess(user);
                    } else {
                        firestore.collection("users").document(user.getUid()).get()
                                .addOnSuccessListener(doc -> {
                                    // We do not mutate the FirebaseUser here; caller can read name from Firestore if needed
                                    if (cb != null) cb.onSuccess(user);
                                })
                                .addOnFailureListener(e -> {
                                    if (cb != null) cb.onError(e);
                                });
                    }
                });
    }

    public static void saveDisplayNameForUser(FirebaseUser user, String displayName, Callback cb) {
        if (user == null || TextUtils.isEmpty(displayName)) {
            if (cb != null) cb.onError(new IllegalArgumentException("User and displayName are required"));
            return;
        }
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                .setDisplayName(displayName)
                .build();
        user.updateProfile(profileUpdates).addOnCompleteListener(upd -> {
            if (!upd.isSuccessful()) {
                if (cb != null) cb.onError(upd.getException());
                return;
            }
            Map<String, Object> userData = new HashMap<>();
            userData.put("displayName", displayName);
            userData.put("isAnonymous", user.isAnonymous());
            userData.put("createdAt", FieldValue.serverTimestamp());
            firestore.collection("users").document(user.getUid())
                    .set(userData)
                    .addOnSuccessListener(ignored -> {
                        if (cb != null) cb.onSuccess(user);
                    })
                    .addOnFailureListener(e -> {
                        if (cb != null) cb.onError(e);
                    });
        });
    }

    public static void upgradeAnonymousToEmail(String email, String password, String displayName, Callback cb) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || !user.isAnonymous()) {
            if (cb != null) cb.onError(new IllegalStateException("No anonymous user to upgrade"));
            return;
        }
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            if (cb != null) cb.onError(new IllegalArgumentException("Email and password are required"));
            return;
        }
        com.google.firebase.auth.AuthCredential credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, password);
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        user.linkWithCredential(credential)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        if (cb != null) cb.onError(task.getException());
                        return;
                    }
                    FirebaseUser updated = task.getResult() != null ? task.getResult().getUser() : auth.getCurrentUser();
                    if (updated == null) {
                        if (cb != null) cb.onError(new IllegalStateException("No user after link"));
                        return;
                    }
                    // Optionally update displayName
                    if (!TextUtils.isEmpty(displayName)) {
                        UserProfileChangeRequest req = new UserProfileChangeRequest.Builder().setDisplayName(displayName).build();
                        updated.updateProfile(req);
                    }
                    // Update Firestore user doc with email (and displayName if provided)
                    Map<String, Object> patch = new HashMap<>();
                    patch.put("email", email);
                    if (!TextUtils.isEmpty(displayName)) patch.put("displayName", displayName);
                    firestore.collection("users").document(updated.getUid()).set(patch, com.google.firebase.firestore.SetOptions.merge())
                            .addOnSuccessListener(ignored -> { if (cb != null) cb.onSuccess(updated); })
                            .addOnFailureListener(e -> { if (cb != null) cb.onError(e); });
                });
    }
}
