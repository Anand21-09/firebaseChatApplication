package com.example.firebasechatapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.firebasechatapp.model.UserModel;
import com.example.firebasechatapp.utils.FirebaseUtil;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;

public class LoginUsernameActivity extends AppCompatActivity {

    private EditText usernameInput;
    private Button letMeInBtn;
    private ProgressBar progressBar;

    private String phoneNumber;
    private UserModel userModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login_username);

        // -------- SAFE EDGE TO EDGE --------
        View root = findViewById(R.id.main);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(
                        systemBars.left,
                        systemBars.top,
                        systemBars.right,
                        systemBars.bottom
                );
                return insets;
            });
        }

        usernameInput = findViewById(R.id.login_username);
        letMeInBtn = findViewById(R.id.login_letmeinButton);
        progressBar = findViewById(R.id.login_usernameprogressbar);

        // -------- GET PHONE NUMBER SAFELY --------
        phoneNumber = getIntent().getStringExtra("phone");

        if (phoneNumber == null && FirebaseAuth.getInstance().getCurrentUser() != null) {
            phoneNumber = FirebaseAuth.getInstance()
                    .getCurrentUser()
                    .getPhoneNumber();
        }

        if (phoneNumber == null) {
            finish();
            return;
        }

        getUsername();

        letMeInBtn.setOnClickListener(v -> setUsername());
    }

    // -------- SAVE USERNAME --------
    private void setUsername() {
        String username = usernameInput.getText().toString().trim();

        if (username.length() < 3) {
            usernameInput.setError("Username must be at least 3 characters");
            return;
        }

        setInProgress(true);

        if (userModel == null) {
            userModel = new UserModel(
                    phoneNumber,
                    username,
                    Timestamp.now(),
                    FirebaseUtil.currentUserId()


            );
        } else {
            userModel.setUsername(username);
        }

        FirebaseUtil.currentUserDetails()
                .set(userModel)
                .addOnCompleteListener(task -> {
                    setInProgress(false);
                    if (task.isSuccessful()) {
                        Intent intent = new Intent(
                                LoginUsernameActivity.this,
                                MainActivity.class
                        );
                        intent.setFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK |
                                        Intent.FLAG_ACTIVITY_CLEAR_TASK
                        );
                        startActivity(intent);
                    } else {
                        usernameInput.setError("Something went wrong. Try again.");
                    }
                });
    }

    // -------- FETCH EXISTING USER --------
    private void getUsername() {
        setInProgress(true);

        FirebaseUtil.currentUserDetails()
                .get()
                .addOnCompleteListener(this::handleUserFetch);
    }

    private void handleUserFetch(@NonNull Task<DocumentSnapshot> task) {
        setInProgress(false);

        if (task.isSuccessful() && task.getResult() != null) {
            userModel = task.getResult().toObject(UserModel.class);
            if (userModel != null) {
                usernameInput.setText(userModel.getUsername());
            }
        }
    }

    // -------- UI STATE --------
    private void setInProgress(boolean inProgress) {
        progressBar.setVisibility(inProgress ? View.VISIBLE : View.GONE);
        letMeInBtn.setVisibility(inProgress ? View.GONE : View.VISIBLE);
    }
}
