package com.doan.studyy.features.message.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.data.model.GroupMessageRemote;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.databinding.S11MessageChatFragmentBinding;
import com.doan.studyy.databinding.S11MessageChatItemBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.viewmodel.GroupHubViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Màn "Trò chuyện" của nhóm đang mở: tải tin nhắn thật, gửi tin, và hỏi tin mới
 * mỗi {@value #POLL_MS} ms khi màn hình còn hiển thị.
 */
public final class MessageChatFragment extends BaseScreenFragment {

    private static final long POLL_MS = 3000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private GroupHubViewModel vm;
    private S11MessageChatFragmentBinding binding;
    private long groupId;
    private long lastId;
    private boolean polling;

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            if (binding == null || !polling) {
                return;
            }
            vm.loadMessages(groupId, lastId == 0 ? null : lastId);
            handler.postDelayed(this, POLL_MS);
        }
    };

    public MessageChatFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(this).get(GroupHubViewModel.class);

        GroupRemote group = GroupState.current();
        if (group == null) {
            Toast.makeText(requireContext(), "Chưa chọn nhóm", Toast.LENGTH_SHORT).show();
            return;
        }
        binding = S11MessageChatFragmentBinding.bind(view);
        groupId = group.getId();

        binding.tvMessageChatTitle.setText(group.getName());
        binding.tvMessageChatSubtitle.setText(group.getMemberCount() + " thành viên");
        // Màn cài đặt chat và đính kèm chưa có chức năng thật.
        binding.ivMessageChatSettings.setVisibility(View.GONE);
        binding.ivMessageAttach.setVisibility(View.GONE);

        binding.llMessagesContainer.removeAllViews();

        binding.ivMessageSend.setOnClickListener(v -> {
            String text = binding.etMessageInput.getText().toString().trim();
            if (text.isEmpty()) {
                return;
            }
            binding.etMessageInput.setText("");
            vm.send(groupId, text);
        });

        vm.messages.observe(getViewLifecycleOwner(), r -> {
            if (r == null || !r.isSuccess() || r.getData() == null) {
                return;
            }
            append(r.getData());
        });
        vm.sent.observe(getViewLifecycleOwner(), r -> {
            if (r == null || r.isLoading()) {
                return;
            }
            if (r.isSuccess() && r.getData() != null) {
                append(java.util.Collections.singletonList(r.getData()));
            } else if (r.isError()) {
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_SHORT).show();
            }
            vm.consume(vm.sent);
        });

        vm.loadMessages(groupId, null);
    }

    @Override
    public void onStart() {
        super.onStart();
        polling = true;
        handler.postDelayed(poll, POLL_MS);
    }

    @Override
    public void onStop() {
        polling = false;
        handler.removeCallbacks(poll);
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacks(poll);
        binding = null;
        super.onDestroyView();
    }

    /** Thêm các tin chưa có (theo id) vào cuối danh sách rồi cuộn xuống. */
    private void append(@NonNull List<GroupMessageRemote> items) {
        if (binding == null) {
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int pad = (int) (48 * getResources().getDisplayMetrics().density);
        boolean added = false;
        for (GroupMessageRemote m : items) {
            if (m.getId() <= lastId) {
                continue;
            }
            lastId = m.getId();
            S11MessageChatItemBinding row =
                    S11MessageChatItemBinding.inflate(inflater, binding.llMessagesContainer, false);
            String who = m.isMine() ? "Bạn" : m.getSenderName();
            row.tvMessageSenderInfo.setText(who + " · " + time(m.getCreatedAt()));
            row.tvMessageContent.setText(m.getContent());

            ViewGroup.LayoutParams lp = row.getRoot().getLayoutParams();
            if (lp instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) lp;
                p.setMarginStart(m.isMine() ? pad : p.getMarginStart());
                p.setMarginEnd(m.isMine() ? p.getMarginEnd() : pad);
                row.getRoot().setLayoutParams(p);
            }
            binding.llMessagesContainer.addView(row.getRoot());
            added = true;
        }
        if (added) {
            binding.scrollMessages.post(() -> {
                if (binding != null) {
                    binding.scrollMessages.fullScroll(View.FOCUS_DOWN);
                }
            });
        }
    }

    /** ISO UTC (vd 2026-12-04T11:09:09Z) sang giờ máy HH:mm. */
    @NonNull
    private static String time(@Nullable String iso) {
        if (iso == null || iso.length() < 19) {
            return "";
        }
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d = in.parse(iso.substring(0, 19));
            return d == null ? "" : new SimpleDateFormat("HH:mm", Locale.getDefault()).format(d);
        } catch (java.text.ParseException e) {
            return "";
        }
    }
}
