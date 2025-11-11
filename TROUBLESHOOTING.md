# Firebase Connection Troubleshooting Guide

## Quick Test

I've added a **"Test Firebase Connection"** button to the login screen. 

**Steps:**
1. Rebuild and reinstall the app
2. Launch the app
3. Tap "Test Firebase Connection" button at the bottom
4. Watch for the toast message

**Expected Results:**
- ✓ "Firebase Auth working!" = Everything is fine, proceed to sign up
- ✗ "Firebase Auth error: ..." = Shows the exact error

## Common Issues & Solutions

### Issue 1: "No response from server."

**Cause:** Google Play Services is missing.

**Solution:**
1. Open **Google Play Store** on your device
2. Search for **"Google Play services"**
3. Tap **Update** if available
4. Restart your device
5. Try the app again

**If no update available:**
- Settings → Apps → Google Play services → Enable
- Settings → Apps → Google Play services → Clear Cache
- Restart device

### Issue 2: "Google Play Services required but not available"

**Cause:** Device doesn't have Google Play Services installed.

**Solution:**
- Use a different device with Google Play Services
- Or use an **Android Emulator** with Google APIs:
  1. Android Studio → Device Manager
  2. Create Device
  3. Choose system image **with Google APIs**
  4. Run app on that emulator

### Issue 3: Firebase Console Configuration

**Check these settings in Firebase Console:**

1. **Authentication**
   - Go to Firebase Console → Authentication
   - Click "Get Started" if you see it
   - Sign-in method tab
   - Enable **Email/Password**
   - Enable **Anonymous**

2. **Firestore Database**
   - Go to Firestore Database
   - If it says "Create database", click it
   - Choose **Production mode** or **Test mode**
   - Select a region (use default)
   - Wait for database creation to complete

3. **Rules Deployment**
   - Go to Firestore → Rules tab
   - Copy rules from `firestore.rules` file
   - Paste and click **Publish**

### Issue 4: Network/Connectivity

**Check:**
- Device has active internet connection (Wi-Fi or mobile data)
- Try opening a website in browser
- Try switching between Wi-Fi and mobile data
- Disable VPN if active
- Check if firewall/antivirus is blocking connections

### Issue 5: Device Date/Time

**Fix:**
- Settings → Date & time
- Enable **"Use network-provided time"**
- Restart device

### Issue 6: App Not Using Latest Build

**Ensure fresh install:**
1. Uninstall app completely from device
2. Android Studio: File → Invalidate Caches
3. Build → Clean Project
4. Build → Rebuild Project
5. Run ▶

## Firebase Console Checklist

Go to: https://console.firebase.google.com/project/ledger-d37a6

### 1. Project Overview
- [ ] Project exists and loads
- [ ] Package name shows: `com.larrymwanamwale.ledger`

### 2. Authentication
- [ ] Email/Password: **Enabled** ✓
- [ ] Anonymous: **Enabled** ✓
- [ ] Users tab loads (may be empty initially)

### 3. Firestore Database
- [ ] Database exists and status is **Ready**
- [ ] Rules tab shows custom rules (not default)
- [ ] Rules include:
  ```javascript
  match /users/{userId} {
    allow read, write: if request.auth != null && request.auth.uid == userId;
  }
  match /months/{userId}/records/{monthKey} {
    allow read, write: if request.auth != null && request.auth.uid == userId;
  }
  ```

### 4. Project Settings
- [ ] google-services.json downloaded
- [ ] Package name: `com.larrymwanamwale.ledger`
- [ ] SHA-1 certificate added (for release builds)

## Using the Test Button

The test button performs these checks:
1. Gets Firebase Auth instance
2. Attempts to fetch sign-in methods for a test email
3. Reports success or specific error

**Interpret Results:**

| Toast Message | Meaning | Action |
|--------------|---------|--------|
| ✓ Firebase Auth working! | All good! | Proceed to sign up/login |
| ✗ Firebase Auth error: INVALID_API_KEY | Wrong google-services.json | Re-download from Firebase Console |
| ✗ Firebase Auth error: NETWORK_ERROR | No internet | Check connection |
| ✗ Connection failed: timeout | Play Services issue | Update Play Services |
| ✗ Firebase error: ... | Various | Check Logcat for details |

## Logcat Monitoring

**Filter by tag:** `LoginActivity`

**Key log messages:**
```
✓ "Firebase projectId: ledger-d37a6" = Initialized correctly
✓ "FirebaseAuth instance obtained" = Auth SDK loaded
✓ "Firebase Auth is reachable!" = Server responding
✗ "Firebase Auth failed" + exception = Check exception details
```

## Still Not Working?

### Option 1: Test on Emulator
1. Create emulator with **Google Play** (not just Google APIs)
2. Wait for Play Store to fully load in emulator
3. Update Play Services in emulator
4. Run app on emulator

### Option 2: Check Firebase Status
- Visit: https://status.firebase.google.com/
- Ensure no outages

### Option 3: Verify google-services.json
```bash
# Check package name matches
cat app/google-services.json | grep package_name
# Should show: "package_name": "com.larrymwanamwale.ledger"
```

### Option 4: Enable Debug Logging
Add this to `LoginActivity.onCreate()` before Firebase calls:
```java
FirebaseAuth.getInstance().useAppLanguage("en");
com.google.firebase.firestore.FirebaseFirestore.setLoggingEnabled(true);
```

## Success Indicators

When everything works correctly:
1. App launches
2. Shows "Ready: ledger-d37a6" toast
3. Test button shows "✓ Firebase Auth working!"
4. Sign up/login completes within 2-3 seconds
5. Navigates to MainActivity
6. Data appears in Firebase Console → Firestore

## Emergency Fallback

If nothing works after all steps:
1. Create a NEW Firebase project
2. Download NEW google-services.json
3. Replace in app folder
4. Update Firestore rules
5. Rebuild completely

---

**Need more help?** Share:
1. Toast message from "Test Firebase Connection" button
2. Logcat output (tag: LoginActivity)
3. Device model and Android version
4. Google Play Services version (Settings → Apps → Google Play services)
