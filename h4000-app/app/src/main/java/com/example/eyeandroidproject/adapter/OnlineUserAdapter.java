package com.example.eyeandroidproject.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eyeandroidproject.OV.OnlineUser;
import com.example.eyeandroidproject.R;

import java.util.ArrayList;
import java.util.List;

public class OnlineUserAdapter extends RecyclerView.Adapter<OnlineUserAdapter.ViewHolder> {

    private List<OnlineUser> users = new ArrayList<>();
    private OnCallClickListener callClickListener;

    public interface OnCallClickListener {
        void onCallClick(OnlineUser user);
    }

    public OnlineUserAdapter(OnCallClickListener listener) {
        this.callClickListener = listener;
    }

    public void setUsers(List<OnlineUser> users) {
        this.users = users != null ? users : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_online_user, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OnlineUser user = users.get(position);
        holder.bind(user);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvUserIcon;
        TextView tvDisplayName;
        TextView tvDeviceType;
        TextView tvStatus;
        Button btnCall;
        private final Runnable clearCallFeedback;

        ViewHolder(View itemView) {
            super(itemView);
            tvUserIcon = itemView.findViewById(R.id.tv_user_icon);
            tvDisplayName = itemView.findViewById(R.id.tv_display_name);
            tvDeviceType = itemView.findViewById(R.id.tv_device_type);
            tvStatus = itemView.findViewById(R.id.tv_status);
            btnCall = itemView.findViewById(R.id.btn_call);
            clearCallFeedback = () -> btnCall.setActivated(false);
        }

        void bind(OnlineUser user) {
            btnCall.removeCallbacks(clearCallFeedback);
            btnCall.setActivated(false);
            tvDisplayName.setText(user.getDisplayName());
            tvDeviceType.setText(user.getDeviceTypeText());
            tvStatus.setText("状态：" + user.getStatusText());

            // 设置图标
            if ("WEB".equals(user.getDeviceType())) {
                tvUserIcon.setText("💻");
            } else if ("ANDROID".equals(user.getDeviceType())) {
                tvUserIcon.setText("📱");
            } else {
                tvUserIcon.setText("👤");
            }

            // 设置状态颜色
            String status = user.getCallStatus();
            if ("IDLE".equals(status)) {
                tvStatus.setTextColor(0xFF4CAF50); // 绿色
                btnCall.setEnabled(true);
                btnCall.setText("呼叫");
            } else if ("CALLING".equals(status)) {
                tvStatus.setTextColor(0xFFFFC107); // 黄色
                btnCall.setEnabled(false);
                btnCall.setText("呼叫中");
            } else if ("IN_CALL".equals(status)) {
                tvStatus.setTextColor(0xFFF44336); // 红色
                btnCall.setEnabled(false);
                btnCall.setText("通话中");
            } else {
                tvStatus.setTextColor(0xFF9E9E9E); // 灰色
                btnCall.setEnabled(false);
                btnCall.setText("不可用");
            }

            // 呼叫按钮点击事件
            btnCall.setOnClickListener(v -> {
                if (callClickListener != null && "IDLE".equals(user.getCallStatus())) {
                    btnCall.removeCallbacks(clearCallFeedback);
                    btnCall.setActivated(true);
                    btnCall.postDelayed(clearCallFeedback, btnCall.getResources()
                            .getInteger(R.integer.action_button_feedback_ms));
                    callClickListener.onCallClick(user);
                }
            });
        }
    }


    /** Use the same ordering and availability rule as the list. Never pick a user implicitly. */
    public boolean callAt(int index) {
        if (index < 0 || index >= users.size() || callClickListener == null) return false;
        OnlineUser user = users.get(index);
        if (!"IDLE".equals(user.getCallStatus())) return false;
        callClickListener.onCallClick(user);
        return true;
    }
}
