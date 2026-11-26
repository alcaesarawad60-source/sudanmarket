package sd.sudan.market;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.SignInButton;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private GoogleSignInClient googleSignInClient;

    private LinearLayout authContainer;
    private CoordinatorLayout marketContainer;
    private ProgressBar authProgress;
    private TextView tvAuthError;
    private TextView tvUserBadge;

    private ListingAdapter adapter;
    private final List<Listing> allListings = new ArrayList<>();
    private String activeFilter = "الكل";

    private final ActivityResultLauncher<Intent> signInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    if (account != null && account.getIdToken() != null) {
                        firebaseAuthWithGoogle(account.getIdToken());
                    } else {
                        showAuthError("تعذر الحصول على رمز حساب قوقل.");
                    }
                } catch (ApiException e) {
                    showAuthError("فشل تسجيل الدخول بقوقل (كود: " + e.getStatusCode() + "). تأكد من SHA-1 في Firebase.");
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        authContainer = findViewById(R.id.authContainer);
        marketContainer = findViewById(R.id.marketContainer);
        authProgress = findViewById(R.id.authProgress);
        tvAuthError = findViewById(R.id.tvAuthError);
        tvUserBadge = findViewById(R.id.tvUserBadge);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

        SignInButton btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        btnGoogleSignIn.setSize(SignInButton.SIZE_WIDE);
        btnGoogleSignIn.setOnClickListener(v -> {
            tvAuthError.setText("");
            authProgress.setVisibility(View.VISIBLE);
            Intent signInIntent = googleSignInClient.getSignInIntent();
            signInLauncher.launch(signInIntent);
        });

        ImageButton btnSignOut = findViewById(R.id.btnSignOut);
        btnSignOut.setOnClickListener(v -> {
            mAuth.signOut();
            googleSignInClient.signOut().addOnCompleteListener(this, task -> updateUI(null));
        });

        RecyclerView recyclerView = findViewById(R.id.recyclerListings);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ListingAdapter();
        recyclerView.setAdapter(adapter);

        ChipGroup chipGroup = findViewById(R.id.chipGroupCategories);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipDalala) activeFilter = "الدلالة";
            else if (id == R.id.chipElectronics) activeFilter = "أجهزة إلكترونية";
            else if (id == R.id.chipTv) activeFilter = "تلفزيونات";
            else if (id == R.id.chipFridge) activeFilter = "ثلاجات";
            else activeFilter = "الكل";
            applyFilter();
        });

        FloatingActionButton fabAdd = findViewById(R.id.fabAddListing);
        fabAdd.setOnClickListener(v -> showAddListingDialog());
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateUI(mAuth.getCurrentUser());
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
            authProgress.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                updateUI(mAuth.getCurrentUser());
            } else {
                showAuthError("فشلت المصادقة مع Firebase.");
            }
        });
    }

    private void showAuthError(String msg) {
        authProgress.setVisibility(View.GONE);
        tvAuthError.setText(msg);
    }

    private void updateUI(FirebaseUser user) {
        if (user != null) {
            authContainer.setVisibility(View.GONE);
            marketContainer.setVisibility(View.VISIBLE);
            String name = user.getDisplayName();
            if (TextUtils.isEmpty(name)) name = user.getEmail();
            tvUserBadge.setText(name != null ? name : "مستخدم قوقل");
            listenToFirestoreListings();
        } else {
            marketContainer.setVisibility(View.GONE);
            authContainer.setVisibility(View.VISIBLE);
        }
    }

    private void listenToFirestoreListings() {
        db.collection("listings")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) return;
                    allListings.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Listing item = doc.toObject(Listing.class);
                        if (item != null) {
                            item.id = doc.getId();
                            allListings.add(item);
                        }
                    }
                    applyFilter();
                });
    }

    private void applyFilter() {
        if ("الكل".equals(activeFilter)) {
            adapter.setItems(allListings);
            return;
        }
        List<Listing> filtered = new ArrayList<>();
        for (Listing item : allListings) {
            if (activeFilter.equals(item.category)) {
                filtered.add(item);
            }
        }
        adapter.setItems(filtered);
    }

    private void showAddListingDialog() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_listing, null);
        EditText etTitle = dialogView.findViewById(R.id.etAdTitle);
        Spinner spCategory = dialogView.findViewById(R.id.spAdCategory);
        EditText etPrice = dialogView.findViewById(R.id.etAdPrice);
        EditText etCity = dialogView.findViewById(R.id.etAdCity);

        String[] categories = new String[]{"الدلالة", "أجهزة إلكترونية", "تلفزيونات", "ثلاجات"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        spCategory.setAdapter(spinnerAdapter);

        new AlertDialog.Builder(this)
                .setTitle("إضافة إعلان جديد في Sudan Market")
                .setView(dialogView)
                .setPositiveButton("نشر الإعلان", (dialog, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String category = spCategory.getSelectedItem().toString();
                    String price = etPrice.getText().toString().trim();
                    String city = etCity.getText().toString().trim();

                    if (TextUtils.isEmpty(title)) {
                        Toast.makeText(this, "اكتب عنوان الإعلان أولاً", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (TextUtils.isEmpty(price)) price = "تواصل للسعر";
                    if (TextUtils.isEmpty(city)) city = "السودان";

                    String sellerName = !TextUtils.isEmpty(user.getDisplayName()) ? user.getDisplayName() : "عضو Sudan Market";
                    Listing newListing = new Listing(
                            title,
                            category,
                            price,
                            city,
                            sellerName,
                            user.getEmail(),
                            System.currentTimeMillis()
                    );

                    db.collection("listings").add(newListing)
                            .addOnSuccessListener(ref -> Toast.makeText(this, "تم نشر الإعلان بنجاح", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(this, "خطأ في النشر: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
