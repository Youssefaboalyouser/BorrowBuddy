# BorrowBuddy: Start here

Do the steps in order. Do not create a "New Project": the project already exists.

## Step 1. Install Android Studio
1. Download the latest version from https://developer.android.com/studio
2. Install it and choose **Standard** setup. Accept the licenses. The download is large.

## Step 2. Open the project
1. Unzip `BorrowBuddy.zip` somewhere simple, for example `C:\Projects\`.
2. In Android Studio choose **Open** (not New Project).
3. Select the `BorrowBuddy` folder that directly contains `settings.gradle`. Click **Trust Project**.
4. Wait for **Gradle sync** to finish (progress bar at the bottom). The first time can take 10 to 20 minutes and needs internet.
5. If a blue link says an SDK is missing (Android SDK 36 or Build Tools), click it and accept.
6. If it offers to **upgrade** Gradle or the Android Gradle Plugin, ignore it today.

## Step 3. Create the Firebase project (in your browser)
1. Go to https://console.firebase.google.com and create a project named `BorrowBuddy`. You can turn Google Analytics off.
2. On the project page, add an **Android** app.
3. Package name, exactly: `com.borrowbuddy.app`. Leave SHA-1 empty.
4. Download **google-services.json**. The name must stay exactly that (not `google-services (1).json`).
5. Put it inside `BorrowBuddy/app/`, next to the `build.gradle` of the app folder.
6. Skip the console's "add SDK" steps. They are already done.
7. Back in Android Studio: **File > Sync Project with Gradle Files**.

## Step 4. Turn on login
1. In the Firebase console menu, open **Authentication** and click **Get started**.
2. **Sign-in method > Email/Password**: enable the first switch and **Save**.

## Step 5. Turn on the database
1. Open **Firestore Database** and click **Create database**.
2. Keep the default edition and database ID, pick a location in Europe, and choose **Production mode**.
3. Open the **Rules** tab. Delete what is there, paste everything from the file `firestore.rules`, and click **Publish**.

## Step 6. Run the app
Choose one:
- **Emulator:** Device Manager > add a device > pick a Pixel phone > download the suggested system image > Finish.
- **Your phone:** Settings > About phone > tap **Build number** 7 times. Then in Developer options turn on **USB debugging** and connect the cable.

Select the device at the top of Android Studio and press the green **Run** button.

## Step 7. Test it
| # | Do this | You should see |
|---|---|---|
| 1 | Open the app | Splash, then Login |
| 2 | Press Login with empty fields | "This field is required" |
| 3 | Sign up with `test@gmail.com` (fill all fields) | "Use your college email" |
| 4 | Sign up with two different passwords | "Passwords do not match" |
| 5 | Sign up with `test1@cu.edu.eg`, password `test1234` | "Account created", then "Welcome, your name" |
| 6 | Firebase console > Authentication > Users | The new email |
| 7 | Firestore Database > users | One document with 7 fields, role `MEMBER` |
| 8 | Close the app fully and open it again | Goes straight to Home |
| 9 | Press Logout, then the phone's Back button | Login screen, and Back does not return to Home |
| 10 | Login with a wrong password | "Wrong email or password" |
| 11 | Login with the right password | Home |
| 12 | Sign up again with the same email | "This email already has an account" |
| 13 | Logout, turn on airplane mode, try to login | "No connection" |

If all 13 pass, your part works.

## If something fails
| Problem | Fix |
|---|---|
| Red text: "Firebase is not set up yet" | `google-services.json` is not in `app/`, or you did not sync. See Step 3. |
| Error mentions `CONFIGURATION_NOT_FOUND` or "not allowed" | Email/Password is not enabled. See Step 4. |
| "Profile could not be saved... PERMISSION_DENIED" | The rules were not published. See Step 5. |
| "Profile could not be saved... NOT_FOUND" | The Firestore database was not created. See Step 5. |
| Gradle sync or build fails | Copy the **first** red error from the Build window and send it to Claude. |
| App closes by itself | Open **Logcat**, find `FATAL EXCEPTION`, and send those lines to Claude. |

## Step 8. Share with the team (after the tests pass)
1. In Android Studio: **Git > GitHub > Share Project on GitHub**. Sign in, and keep **Private** checked.
   (If there is no Git menu, use **VCS > Share Project on GitHub**. Install Git if it asks.)
2. On github.com: repository **Settings > Collaborators**, add the four teammates.
3. In Firebase: **Project settings > Users and permissions**, add them if they need the console.
4. `google-services.json` is included in the commit, so teammates can run the app. Keep the repository private.
   If your instructor says not to share it, untick it when committing and send it to them directly.
5. Each teammate clones and works on their own branch (`feature-items`, `feature-borrowing`, ...).

## Where teammates work
All paths start with `app/src/main/`.

| File | Use |
|---|---|
| `java/com/borrowbuddy/app/models/` | Shared models. Do not change without telling the team. |
| `java/com/borrowbuddy/app/utils/Constants.java` | Collection names and the allowed email domain |
| `java/com/borrowbuddy/app/activities/HomeActivity.java` and `res/layout/activity_home.xml` | Walid replaces the placeholder |
| `res/values/colors.xml`, `themes.xml`, `strings.xml` | Shared look and text |
| `AndroidManifest.xml` | Every new Activity must be added here |

Notes for the team:
- Dates (`createdAt`, `pickupDate`, `returnDate`) are `long` milliseconds: `System.currentTimeMillis()`.
- IDs (`uid`, `itemId`, ...) are filled from the document ID when you use `toObject(...)`. Do not save them as fields yourself.
- The rules for items, requests, communities, notifications and reviews are **temporary and open to any logged-in user**.
- Mariam: the rules do not let the app change `averageRating`. Skip that, or agree on a solution first.
- Logout is already on Home. Mariam can move it to Profile.

## To explain in the discussion
- **SplashActivity** asks Firebase if someone is logged in and opens Home or Login.
- **SignUpActivity** checks the inputs, creates the account, then saves `users/{uid}`. If saving fails, it deletes the account so the user can retry.
- **LoginActivity** uses `signInWithEmailAndPassword`.
- **Intent flags** clear old screens, so Back cannot return to Login after logging in.
- **Passwords** are handled by Firebase Authentication. They are not stored in Firestore.
- **The email domain check** is only a basic filter in the app. It does not prove someone is a student, because nobody confirms they own that email.
