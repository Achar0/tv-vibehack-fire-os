package com.amazon.tv.launcher.ui;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

/** Same name as Amazon's home on Fire OS 8, which is how the launcher recognises it. */
public class HomeActivity_vNext extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        TextView text = new TextView(this);
        text.setText("Amazon\u2019s home (stand-in)");
        text.setTextSize(32);
        text.setGravity(Gravity.CENTER);
        text.setBackgroundColor(Color.rgb(0xFF, 0x99, 0x00));
        text.setTextColor(Color.BLACK);
        setContentView(text);
    }
}
