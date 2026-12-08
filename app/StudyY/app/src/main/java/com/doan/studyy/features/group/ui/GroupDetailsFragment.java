package com.doan.studyy.features.group.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.data.model.MeetingRoomInfo;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.features.ban.BanCoordinator;
import com.doan.studyy.databinding.S05GroupDetailsFragmentBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.viewmodel.GroupHubViewModel;
import com.doan.studyy.features.room.data.MeetingClient;

/**
 * Màn "Chi tiết nhóm". Dữ liệu lấy từ server mỗi lần mở. Hai nút cần hành vi
 * riêng vì Figma không khai báo route phù hợp:
 * <ul>
 *   <li><b>Chia sẻ nhóm</b>: mở bảng chia sẻ của hệ thống với mã mời thật
 *       (chỉ thành viên mới có mã); "Sao chép" nằm trong hộp thoại.</li>
 *   <li><b>Rời nhóm</b>: hỏi lại rồi mới rời.</li>
 * </ul>
 */
public final class GroupDetailsFragment extends BaseScreenFragment {

    private static final long ROOM_POLL_MS = 5000L;

    private GroupHubViewModel viewModel;
    private S05GroupDetailsFragmentBinding binding;
    private final android.os.Handler roomHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean roomPolling;
    @Nullable
    private MeetingRoomInfo room;
    @Nullable
    private GroupRemote shown;
    private final Runnable roomPoll = new Runnable() {
        @Override
        public void run() {
            GroupRemote g = GroupState.current();
            if (!roomPolling || binding == null || g == null || !g.isJoined()) {
                return;
            }
            viewModel.loadRoom(g.getId());
            roomHandler.postDelayed(this, ROOM_POLL_MS);
        }
    };

    public GroupDetailsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(GroupHubViewModel.class);

        GroupRemote cached = GroupState.current();
        if (cached == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        binding = S05GroupDetailsFragmentBinding.bind(view);
        bind(cached);

        viewModel.group.observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess() && r.getData() != null) {
                if (r.getData().isBlocked()) {
                    BanCoordinator.groupBanned(r.getData().getId(), r.getData().getName());
                    return;
                }
                GroupState.set(r.getData());
                bind(r.getData());
            } else if (r != null && r.isError()) {
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        viewModel.saved.observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            if (r.isSuccess() && r.getData() != null) {
                viewModel.consume(viewModel.saved);
                GroupState.set(r.getData());
                Toast.makeText(requireContext(), "Đã tham gia nhóm", Toast.LENGTH_SHORT).show();
                bind(r.getData());
            } else if (r.isError()) {
                viewModel.consume(viewModel.saved);
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_LONG).show();
            }
        });
        viewModel.left.observe(getViewLifecycleOwner(), r -> {
            if (r == null) {
                return;
            }
            if (r.isSuccess()) {
                viewModel.consume(viewModel.left);
                GroupRemote g = GroupState.current();
                if (g != null && ("group-" + g.getId()).equals(MeetingClient.currentRoom())) {
                    MeetingClient.leave();
                }
                GroupState.set(null);
                NavController controller = NavHostFragment.findNavController(this);
                if (!controller.popBackStack(R.id.cl_group_rooms_root, false)) {
                    NavRoutes.navigate(controller, R.id.cl_group_rooms_root);
                }
            } else if (r.isError()) {
                viewModel.consume(viewModel.left);
                Toast.makeText(requireContext(), r.getErrorMessage(), Toast.LENGTH_LONG).show();
            }
        });

        viewModel.room.observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess() && r.getData() != null) {
                room = r.getData();
                renderRoom();
            } else if (r != null && r.isError() && r.getError() != null
                    && r.getError().getKind() == ApiException.Kind.FORBIDDEN && shown != null) {
                // Đang là thành viên mà server bảo "không phải thành viên": có thể đã bị chặn.
                BanCoordinator.verify(shown.getId());
            }
        });

        viewModel.loadGroup(cached.getId());
    }

    @Override
    public void onStart() {
        super.onStart();
        renderRoom();
        roomPolling = true;
        roomHandler.post(roomPoll);
    }

    @Override
    public void onStop() {
        roomPolling = false;
        roomHandler.removeCallbacks(roomPoll);
        super.onStop();
    }

    /** Số người đang họp, đã hiệu chỉnh theo việc máy này có đang ở trong phòng hay không. */
    private int roomCount() {
        GroupRemote g = shown;
        if (g == null || room == null) {
            return 0;
        }
        boolean inCallHere = ("group-" + g.getId()).equals(MeetingClient.currentRoom());
        return room.effectiveCount(SessionManager.get().getUserId(), inCallHere);
    }

    /** Dòng mô tả (kèm số người đang họp) và nút vào phòng gọi. */
    private void renderRoom() {
        GroupRemote g = shown;
        if (binding == null || g == null) {
            return;
        }
        int count = roomCount();
        binding.tvGroupDescription.setText(GroupText.members(
                g.getDescription(), g.getMemberCount(), g.getMaxMembers(), g.isJoined(), count));
        binding.btnGroupCall.setText(count > 0
                ? getString(R.string.btn_group_call_with_count, count)
                : getString(R.string.btn_group_call));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void bind(@NonNull GroupRemote group) {
        if (binding == null) {
            return;
        }
        binding.tvGroupName.setText(group.getName());
        shown = group;

        boolean joined = group.isJoined();
        binding.btnGroupJoin.setVisibility(joined ? View.GONE : View.VISIBLE);
        binding.btnGroupLeave.setVisibility(joined ? View.VISIBLE : View.GONE);
        binding.btnGroupCall.setVisibility(joined ? View.VISIBLE : View.GONE);
        binding.btnGroupShare.setVisibility(joined ? View.VISIBLE : View.GONE);
        binding.btnGroupMembers.setVisibility(joined ? View.VISIBLE : View.GONE);
        binding.btnGroupChat.setVisibility(joined ? View.VISIBLE : View.GONE);
        // Danh sách chặn chỉ chủ nhóm mới có quyền xem.
        binding.btnGroupBlockedList.setVisibility(group.isOwner() ? View.VISIBLE : View.GONE);

        renderRoom();
        binding.btnGroupCall.setOnClickListener(v -> NavRoutes.navigate(
                NavHostFragment.findNavController(this), R.id.cl_meeting_room_root));
        binding.btnGroupJoin.setOnClickListener(v -> {
            if (group.isFull()) {
                Toast.makeText(requireContext(), "Nhóm đã đầy", Toast.LENGTH_SHORT).show();
            } else if (group.hasPassword()) {
                NavRoutes.navigate(NavHostFragment.findNavController(this),
                        R.id.cl_group_join_pass_root);
            } else {
                viewModel.join(group.getId(), null);
            }
        });
        binding.btnGroupShare.setOnClickListener(v -> share(group));
        binding.btnGroupLeave.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle("Rời nhóm")
                .setMessage(group.isOwner()
                        ? "Bạn là chủ nhóm. Quyền chủ nhóm sẽ chuyển cho người vào sớm nhất; "
                        + "nếu không còn ai, nhóm sẽ bị xóa."
                        : "Bạn có chắc muốn rời khỏi nhóm này?")
                .setNegativeButton("Ở lại", null)
                .setPositiveButton("Rời nhóm", (d, w) -> viewModel.leave(group.getId()))
                .show());
    }

    /** Mở bảng chia sẻ với mã mời; thêm nút sao chép vào clipboard. */
    private void share(@NonNull GroupRemote group) {
        String code = group.getCode();
        if (code == null || code.isEmpty()) {
            Toast.makeText(requireContext(), "Chưa có mã mời", Toast.LENGTH_SHORT).show();
            return;
        }
        String message = "Tham gia nhóm \"" + group.getName() + "\" trên StudyY.\n"
                + "Mã mời: " + code
                + (group.hasPassword() ? "\n(Nhóm có mật khẩu, hãy hỏi chủ nhóm.)" : "");

        new AlertDialog.Builder(requireContext())
                .setTitle("Mã mời " + code)
                .setMessage("Gửi mã này cho bạn bè. Họ nhập mã ở màn Danh sách nhóm để vào nhóm.")
                .setNeutralButton("Sao chép", (d, w) -> {
                    ClipboardManager clipboard = (ClipboardManager)
                            requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("StudyY", code));
                        Toast.makeText(requireContext(), "Đã sao chép mã mời",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setPositiveButton("Chia sẻ", (d, w) -> {
                    Intent send = new Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, message);
                    startActivity(Intent.createChooser(send, "Chia sẻ nhóm"));
                })
                .setNegativeButton("Đóng", null)
                .show();
    }
}
