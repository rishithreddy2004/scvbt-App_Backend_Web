package com.simats.scvbt.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.google.android.material.button.MaterialButton;
import com.simats.scvbt.R;
import com.simats.scvbt.utils.QrGenerator;
import org.json.JSONObject;
import com.simats.scvbt.network.AuthApi;
import com.simats.scvbt.network.ApiData;
import com.simats.scvbt.network.ApiException;

public class CertificateViewActivity extends AppCompatActivity {
    private String certificateId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_certificate_view);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        certificateId = getIntent().getStringExtra("certificateId");
        String studentName = getIntent().getStringExtra("studentName");
        String degree = getIntent().getStringExtra("degree");
        String institution = getIntent().getStringExtra("institution");
        String type = getIntent().getStringExtra("certificateType");
        String roll = getIntent().getStringExtra("roll");
        String grade = getIntent().getStringExtra("grade");
        String year = getIntent().getStringExtra("year");
        String hash = getIntent().getStringExtra("hash");
        String date = getIntent().getStringExtra("date");
        String uuid = getIntent().getStringExtra("uuid");

        if (studentName != null && studentName.equalsIgnoreCase("Student")) studentName = "";

        String instText = (institution == null || institution.isEmpty() || institution.equalsIgnoreCase("University")) ? "SAVEETHA UNIVERSITY" : institution.toUpperCase();
        if (!instText.contains("UNIVERSITY") && !instText.contains("COLLEGE") && !instText.contains("INSTITUTE")) {
            instText += " UNIVERSITY";
        }
        ((TextView) findViewById(R.id.tvInstitution)).setText(instText);
        TextView tvSig = findViewById(R.id.tvSignature);
        if (tvSig != null) {
            tvSig.setText(toTitleCase(institution == null || institution.isEmpty() || institution.equalsIgnoreCase("University") ? "Saveetha" : institution));
        }

        ((TextView) findViewById(R.id.tvStudentName)).setText(studentName == null || studentName.isEmpty() ? "Unknown Student" : studentName);
        ((TextView) findViewById(R.id.tvDegree)).setText(toTitleCase(degree == null ? "Certificate" : degree));

        String cleanType = (type == null || type.isEmpty() ? "DEGREE" : type.toUpperCase())
                .replace(" CERTIFICATE", "")
                .replace("CERTIFICATE", "")
                .trim();
        if (cleanType.isEmpty()) cleanType = "DEGREE";
        ((TextView) findViewById(R.id.tvType)).setText("OF " + cleanType + " COMPLETION");
        
        TextView tvRoll = findViewById(R.id.tvRoll);
        if (roll != null && !roll.isEmpty()) {
            tvRoll.setText("Roll No: " + roll);
        } else {
            tvRoll.setVisibility(View.GONE);
        }

        TextView tvGrade = findViewById(R.id.tvGrade);
        if (grade != null && !grade.isEmpty()) {
            String text = "with Grade / CGPA: " + grade;
            if (year != null && !year.isEmpty() && !year.equals("0")) {
                text += " · Class of " + year;
            }
            tvGrade.setText(text);
        } else {
            tvGrade.setVisibility(View.GONE);
        }

        String formattedDate = date;
        if (date != null && !date.isEmpty()) {
            if (date.contains("T")) {
                formattedDate = date.substring(0, date.indexOf("T"));
            }
        }
        ((TextView) findViewById(R.id.tvDate)).setText("Date: " + (formattedDate == null ? "" : formattedDate));
        ((TextView) findViewById(R.id.tvHash)).setText("Hash: " + (hash == null ? "" : hash));

        ImageView ivQr = findViewById(R.id.ivQr);
        String qrPayload = "scvbt://verify?uuid=" + (uuid == null ? certificateId : uuid);
        Bitmap qrBmp = QrGenerator.generate(qrPayload, 300);
        if (qrBmp != null) {
            ivQr.setImageBitmap(qrBmp);
        }

        MaterialButton btnShare = findViewById(R.id.btnShare);
        btnShare.setOnClickListener(v -> shareCertificate());
    }

    private void shareCertificate() {
        if (certificateId == null || certificateId.isEmpty()) {
            Toast.makeText(this, "Certificate ID not available", Toast.LENGTH_SHORT).show();
            return;
        }
        btnState(false);
        AuthApi.get(this).get("certificates/" + ApiData.enc(certificateId) + "/share", true, new AuthApi.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                btnState(true);
                String url = data.optString("verificationUrl", "");
                if (url.isEmpty()) {
                    Toast.makeText(CertificateViewActivity.this, "Could not fetch URL", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Verify my SCVBT certificate: " + url);
                startActivity(Intent.createChooser(intent, "Share certificate"));
            }
            @Override
            public void onError(ApiException error) {
                btnState(true);
                Toast.makeText(CertificateViewActivity.this, "Could not prepare share", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void btnState(boolean enabled) {
        MaterialButton btnShare = findViewById(R.id.btnShare);
        btnShare.setEnabled(enabled);
        btnShare.setText(enabled ? "Share Link" : "Preparing...");
    }

    private static String toTitleCase(String s) {
        if (s == null || s.isEmpty()) return s;
        String[] words = s.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}
