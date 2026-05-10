package com.example.firebasechatapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.firebasechatapp.utils.AndroidUtil;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;

import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;

public class LoginOtpActivity extends AppCompatActivity {

    private String phoneNumber;
    private String verificationCode;
    private Long timeoutSeconds = 60L;

    private EditText otpInput;
    private Button nextBtn;
    private ProgressBar progressBar;
    private TextView resendOtpTextView;

    private FirebaseAuth mAuth;
    private PhoneAuthProvider.ForceResendingToken resendingToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login_otp);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        otpInput = findViewById(R.id.login_otp);
        nextBtn = findViewById(R.id.login_nextbutton);
        progressBar = findViewById(R.id.login_progressbar);
        resendOtpTextView = findViewById(R.id.login_resendotptext);

        mAuth = FirebaseAuth.getInstance();

        phoneNumber = getIntent().getStringExtra("phone");
        if (phoneNumber == null) {
            finish();
            return;
        }

        sendOtp(phoneNumber, false);

        nextBtn.setOnClickListener(v -> {
            String enteredOtp = otpInput.getText().toString().trim();

            if (enteredOtp.length() != 6) {
                otpInput.setError("Enter 6 digit OTP");
                return;
            }

            if (verificationCode == null) {
                Toast.makeText(this, "Please wait for OTP", Toast.LENGTH_SHORT).show();
                return;
            }

            PhoneAuthCredential credential =
                    PhoneAuthProvider.getCredential(verificationCode, enteredOtp);
            signIn(credential);
        });

        resendOtpTextView.setOnClickListener(v -> {
            sendOtp(phoneNumber, true);
        });
    }

    // ================= OTP SEND =================

    private void sendOtp(String phoneNumber, boolean isResend) {
        setInProgress(true);
        startResendTimer();

        PhoneAuthOptions.Builder builder =
                PhoneAuthOptions.newBuilder(mAuth)
                        .setPhoneNumber(phoneNumber)
                        .setTimeout(timeoutSeconds, TimeUnit.SECONDS)
                        .setActivity(this)
                        .setCallbacks(callbacks);

        if (isResend && resendingToken != null) {
            builder.setForceResendingToken(resendingToken);
        }

        PhoneAuthProvider.verifyPhoneNumber(builder.build());
    }

    // ================= CALLBACKS =================

    private final PhoneAuthProvider.OnVerificationStateChangedCallbacks callbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                @Override
                public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                    if (credential.getSmsCode() != null) {
                        otpInput.setText(credential.getSmsCode());
                    }
                    signIn(credential);
                }

                @Override
                public void onVerificationFailed(@NonNull FirebaseException e) {
                    setInProgress(false);
                    Toast.makeText(LoginOtpActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
                    Log.e("OTP_ERROR", e.getMessage(), e);
                }

                @Override
                public void onCodeSent(@NonNull String s,
                                       @NonNull PhoneAuthProvider.ForceResendingToken token) {
                    verificationCode = s;
                    resendingToken = token;
                    setInProgress(false);
                    AndroidUtil.showToast(getApplicationContext(), "OTP sent successfully");
                }
            };

    // ================= SIGN IN =================

    private void signIn(PhoneAuthCredential credential) {
        setInProgress(true);

        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(task -> {
                    setInProgress(false);

                    if (task.isSuccessful()) {
                        Intent intent =
                                new Intent(LoginOtpActivity.this, LoginUsernameActivity.class);
                        intent.putExtra("phone", phoneNumber);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(this, "OTP verification failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ================= UI HELPERS =================

    private void setInProgress(boolean inProgress) {
        progressBar.setVisibility(inProgress ? View.VISIBLE : View.GONE);
        nextBtn.setVisibility(inProgress ? View.GONE : View.VISIBLE);
    }

    private void startResendTimer() {
        resendOtpTextView.setEnabled(false);
        Timer timer = new Timer();

        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                runOnUiThread(() -> {
                    timeoutSeconds--;
                    resendOtpTextView.setText(
                            "Resend OTP in " + timeoutSeconds + " seconds"
                    );

                    if (timeoutSeconds <= 0) {
                        timeoutSeconds = 60L;
                        resendOtpTextView.setEnabled(true);
                        timer.cancel();
                    }
                });
            }
        }, 0, 1000);
    }
}
