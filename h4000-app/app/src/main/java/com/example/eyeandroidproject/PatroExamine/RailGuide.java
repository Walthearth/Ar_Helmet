package com.example.eyeandroidproject.PatroExamine;

import android.view.LayoutInflater;
import android.view.View;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.eyeandroidproject.R;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import static com.example.eyeandroidproject.PatroExamine.PatrolStore.str;

/** Reuse the original guide's image and four reading cards for all synced inspection steps. */
final class RailGuide {
    private static final int[] CARD_IDS = {
            R.id.card_section1, R.id.card_section2, R.id.card_section3, R.id.card_section4
    };
    private static final int[] TEXT_IDS = {
            R.id.tv_section1, R.id.tv_section2, R.id.tv_section3, R.id.tv_section4
    };

    final ScrollView view;
    private final TextView title, counter, firstLabel;
    private final CharSequence originalLabel;
    private final View[] cards = new View[CARD_IDS.length];

    RailGuide(LinearLayout parent) {
        view = (ScrollView) LayoutInflater.from(parent.getContext())
                .inflate(R.layout.activity_guide_detail, parent, false);
        view.setBackground(null);
        title = view.findViewById(R.id.tv_detail_title);
        firstLabel = view.findViewById(R.id.tv_section1_label);
        originalLabel = firstLabel.getText();
        // The patrol footer already provides Back. Balance the page count with an equal inset.
        LinearLayout titleRow = (LinearLayout) title.getParent();
        titleRow.setPadding(dp(12), dp(4), dp(12), dp(4));
        titleRow.setMinimumHeight(dp(58));
        View back = view.findViewById(R.id.btn_back);
        back.setVisibility(View.INVISIBLE);
        int side = Math.min(dp(165), view.getResources().getDisplayMetrics().widthPixels / 5);
        back.setLayoutParams(new LinearLayout.LayoutParams(side, 1));
        counter = new TextView(parent.getContext());
        counter.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        counter.setTextColor(0xffffa34d);
        counter.setTextSize(20);
        counter.setPadding(0, 0, dp(24), 0);
        titleRow.addView(counter, new LinearLayout.LayoutParams(side, -2));
        for (int i = 0; i < cards.length; i++) {
            final int index = i;
            cards[i] = view.findViewById(CARD_IDS[i]);
            cards[i].setOnClickListener(v -> select(index));
        }
        view.setOnScrollChangeListener((v, x, y, oldX, oldY) -> selectVisible());
    }

    void bind(String flow, JsonObject step, int position, int total) {
        title.setText("步骤" + (position + 1) + "：" + str(step, "q"));
        counter.setText("第 " + (position + 1) + " / " + total + " 项");
        firstLabel.setText("bogie".equals(flow) ? "检查内容" : originalLabel);
        JsonArray guide = step.getAsJsonArray("guide");
        for (int i = 0; i < TEXT_IDS.length; i++) {
            TextView body = view.findViewById(TEXT_IDS[i]);
            body.setText(guide.get(i).getAsString());
        }

        // Only use the reviewed fan photo for the matching task, never by page number.
        boolean fan = "ctcs".equals(flow) && "机柜检修".equals(str(step, "g"))
                && "外观清洁，风扇，机柜通风是否正常？".equals(str(step, "q").trim());
        ImageView image = view.findViewById(R.id.image1);
        image.setImageResource(fan ? R.drawable.ctcs_cabinet_fan : 0);
        image.setContentDescription(fan ? "机柜风扇参考图" : null);
        view.findViewById(R.id.image2).setVisibility(View.GONE);
        view.findViewById(R.id.card_images).setVisibility(fan ? View.VISIBLE : View.GONE);
        view.scrollTo(0, 0);
        view.post(this::selectVisible);
    }

    private int dp(int n) {
        return Math.round(n * view.getResources().getDisplayMetrics().density);
    }

    private void select(int index) {
        for (int i = 0; i < cards.length; i++) cards[i].setSelected(i == index);
    }

    private void selectVisible() {
        int focusY = view.getScrollY() + view.getHeight() / 3;
        int index = 0;
        for (int i = 1; i < cards.length; i++) {
            if (cards[i].getTop() <= focusY) index = i;
        }
        if (view.getScrollY() + view.getHeight() >= view.getChildAt(0).getHeight() - 4) {
            index = cards.length - 1;
        }
        select(index);
    }
}
