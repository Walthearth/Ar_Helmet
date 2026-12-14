package com.example.eyeandroidproject.PatroExamine;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eyeandroidproject.R;

import java.util.List;

public class FaultAdapter extends RecyclerView.Adapter<FaultAdapter.VH> {

    public interface OnFaultClickListener {
        void onFaultClick(GuideData.FaultItem item);
    }

    private final List<GuideData.FaultItem> items;
    private final OnFaultClickListener listener;

    public FaultAdapter(List<GuideData.FaultItem> items, OnFaultClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_fault, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        GuideData.FaultItem item = items.get(position);
        holder.title.setText("故障" + item.index + "：" + item.name);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onFaultClick(item);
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
}




