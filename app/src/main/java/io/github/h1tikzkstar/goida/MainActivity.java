package io.github.h1tikzkstar.goida;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView view = new TextView(this);
        view.setText("Goida\n\nЧтобы добавить виджет: удерживай пустое место на главном экране → Виджеты → Goida → перетащи виджет на экран.");
        view.setTextSize(18);
        view.setPadding(28, 36, 28, 36);
        setContentView(view);
    }
}
