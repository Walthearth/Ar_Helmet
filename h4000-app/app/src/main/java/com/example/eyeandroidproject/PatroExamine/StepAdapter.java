package com.example.eyeandroidproject.PatroExamine;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eyeandroidproject.R;

import java.util.List;

public class StepAdapter extends RecyclerView.Adapter<StepAdapter.VH> {

    public interface OnStepClickListener {
        void onStepClick(GuideData.StepItem item);
    }

    private final List<GuideData.StepItem> items;
    private final OnStepClickListener listener;

    public StepAdapter(List<GuideData.StepItem> items, OnStepClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_step, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        GuideData.StepItem item = items.get(position);
        holder.title.setText("步骤" + formatStepIndex(item.index) + "：" + item.name);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onStepClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items == null ? 0 : items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView title;
        public VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_title);
        }
    }

    private String formatStepIndex(int index) {
        if (index <= 0) {
            return String.valueOf(index);
        }
        final String[] digits = {"零", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
        if (index < 10) {
            return digits[index];
        }
        if (index == 10) {
            return "十";
        }
        if (index < 20) {
            return "十" + digits[index % 10];
        }
        if (index < 100) {
            int tens = index / 10;
            int ones = index % 10;
            return digits[tens] + "十" + (ones == 0 ? "" : digits[ones]);
        }
        return String.valueOf(index);
    }
}




