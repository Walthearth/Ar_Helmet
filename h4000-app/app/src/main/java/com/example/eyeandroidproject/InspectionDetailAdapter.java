package com.example.eyeandroidproject;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class InspectionDetailAdapter extends RecyclerView.Adapter<InspectionDetailAdapter.DetailViewHolder> {
    
    private Context context;
    private List<InspectionTaskDetail> taskDetails;
    
    public InspectionDetailAdapter(Context context, List<InspectionTaskDetail> taskDetails) {
        this.context = context;
        this.taskDetails = taskDetails;
    }
    
    @NonNull
    @Override
    public DetailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_inspection_detail, parent, false);
        return new DetailViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull DetailViewHolder holder, int position) {
        InspectionTaskDetail detail = taskDetails.get(position);
        holder.bind(detail);
    }
    
    @Override
    public int getItemCount() {
        return taskDetails.size();
    }
    
    static class DetailViewHolder extends RecyclerView.ViewHolder {
        private TextView taskNameText;
        private TextView taskDescriptionText;
        private TextView taskStatusText;
        private TextView taskResultText;
        
        public DetailViewHolder(@NonNull View itemView) {
            super(itemView);
            taskNameText = itemView.findViewById(R.id.taskNameText);
            taskDescriptionText = itemView.findViewById(R.id.taskDescriptionText);
            taskStatusText = itemView.findViewById(R.id.taskStatusText);
            taskResultText = itemView.findViewById(R.id.taskResultText);
        }
        
        public void bind(InspectionTaskDetail detail) {
            taskNameText.setText(detail.taskName);
            taskDescriptionText.setText(detail.taskDescription);
            taskStatusText.setText(detail.status);
            taskResultText.setText(detail.result);
            
            // 设置状态颜色
            if (detail.status.equals("正常")) {
                taskStatusText.setTextColor(0xFF4CAF50);
                taskStatusText.setBackgroundResource(R.drawable.status_normal_bg);
            } else {
                taskStatusText.setTextColor(0xFFF44336);
                taskStatusText.setBackgroundResource(R.drawable.status_abnormal_bg);
            }
        }
    }
}
