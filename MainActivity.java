package com.abdullah.signalpro;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 1001;
    private MediaProjectionManager projectionManager;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        projectionManager = (MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(28, 40, 28, 28);

        TextView title = new TextView(this);
        title.setText("Abdullah Signal Pro");
        title.setTextSize(25);
        title.setPadding(0, 0, 0, 18);
        layout.addView(title);

        TextView info = new TextView(this);
        info.setText("Pocket Option chart helper\n\nএই পরীক্ষামূলক সংস্করণ স্ক্রিনের রঙ বিশ্লেষণ করে একটি আনুমানিক ইঙ্গিত দেখায়। এটি ক্যান্ডেল/দাম নির্ভুলভাবে শনাক্ত করে না এবং লাভের নিশ্চয়তা দেয় না।");
        info.setTextSize(16);
        layout.addView(info);

        Button overlay = new Button(this);
        overlay.setText("১. Floating panel permission দিন");
        overlay.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else Toast.makeText(this, "Permission দেওয়া আছে", Toast.LENGTH_SHORT).show();
        });
        layout.addView(overlay);

        Button start = new Button(this);
        start.setText("২. Screen analysis চালু করুন");
        start.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "আগে Floating panel permission দিন", Toast.LENGTH_LONG).show();
                return;
            }
            startActivityForResult(projectionManager.createScreenCaptureIntent(), REQUEST_CAPTURE);
        });
        layout.addView(start);

        Button stop = new Button(this);
        stop.setText("৩. বন্ধ করুন");
        stop.setOnClickListener(v -> stopService(new Intent(this, CaptureService.class)));
        layout.addView(stop);
        setContentView(layout);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE && resultCode == RESULT_OK && data != null) {
            Intent service = new Intent(this, CaptureService.class);
            service.putExtra("resultCode", resultCode);
            service.putExtra("data", data);
            startForegroundService(service);
            Toast.makeText(this, "Screen analysis শুরু হয়েছে", Toast.LENGTH_LONG).show();
        }
    }
}
