package com.doan.studyy.features.room.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.data.model.MeetingGrant;
import com.doan.studyy.databinding.S12MeetingParticipant1ItemBinding;
import com.doan.studyy.databinding.S12MeetingParticipant2ItemBinding;
import com.doan.studyy.databinding.S12MeetingRoomFragmentBinding;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.room.data.MeetingClient;
import com.doan.studyy.features.room.viewmodel.MeetingRoomViewModel;

import io.livekit.android.renderer.TextureViewRenderer;

import java.util.ArrayList;
import java.util.List;

/**
 * Màn "Phòng gọi": vào phòng LiveKit của nhóm đang chọn, hiện người tham gia,
 * bật/tắt mic, camera và chia sẻ màn hình. Cuộc gọi sống ngoài vòng đời màn hình
 * (mở Menu/Thiết bị không ngắt cuộc gọi); chỉ nút "Thoát" hoặc Back + xác nhận
 * mới rời phòng.
 *
 * <p>Video camera và màn hình chia sẻ vẽ trong ô người tham gia; ô lớn ưu tiên
 * người đang chia sẻ màn hình.
 */
public final class MeetingRoomFragment extends BaseScreenFragment {

    private MeetingRoomViewModel viewModel;
    private S12MeetingRoomFragmentBinding binding;
    private String roomName;
    private final List<S12MeetingParticipant2ItemBinding> tiles = new ArrayList<>();
    @Nullable
    private AlertDialog dialog;

    private final ActivityResultLauncher<String> audioPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted && getContext() != null) {
                    Toast.makeText(requireContext(),
                            "Chưa cấp quyền micro nên bạn chỉ nghe được.",
                            Toast.LENGTH_LONG).show();
                }
                connect();
            });

    private final ActivityResultLauncher<String> cameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    MeetingClient.toggleCamera();
                } else if (getContext() != null) {
                    Toast.makeText(requireContext(), "Chưa cấp quyền camera.",
                            Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Intent> screenCapture =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    MeetingClient.startScreenShare(result.getData());
                } else if (getContext() != null) {
                    Toast.makeText(requireContext(), "Bạn đã từ chối chia sẻ màn hình.",
                            Toast.LENGTH_SHORT).show();
                }
            });

    private final MeetingClient.Listener listener = new MeetingClient.Listener() {
        @Override
        public void onShareFailed(@NonNull String message) {
            if (getContext() != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        }

        @Override
        public void onChanged() {
            if (binding != null) {
                render();
            }
        }

        @Override
        public void onFailed(@NonNull String message) {
            if (getContext() != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                NavHostFragment.findNavController(MeetingRoomFragment.this).popBackStack();
            }
        }
    };

    public MeetingRoomFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MeetingRoomViewModel.class);

        GroupRemote group = GroupState.current();
        if (group == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        binding = S12MeetingRoomFragmentBinding.bind(view);
        roomName = "group-" + group.getId();
        binding.tvMeetingRoomTitle.setText(group.getName());

        binding.btnMeetingMic.setOnClickListener(v -> MeetingClient.toggleMic());
        binding.btnMeetingCamera.setOnClickListener(v -> toggleCamera());
        binding.btnMeetingLeave.setOnClickListener(v -> leaveNow());
        binding.btnMeetingShare.setOnClickListener(v -> toggleShare());
        binding.btnBack.setOnClickListener(v -> confirmLeave());
        binding.ivMeetingSettings.setOnClickListener(this::showMenu);
        // Chat của nhóm đang gọi; cuộc gọi vẫn chạy nền khi sang màn chat.
        binding.btnMeetingChat.setOnClickListener(v -> NavRoutes.navigate(
                NavHostFragment.findNavController(this), R.id.cl_message_chat_root));
        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        confirmLeave();
                    }
                });

        viewModel.getGrant().observe(getViewLifecycleOwner(), r -> {
            if (r == null || !r.isSuccess() || r.getData() == null) {
                return;
            }
            MeetingGrant g = r.getData();
            viewModel.clearGrant();
            MeetingClient.join(requireContext().getApplicationContext(),
                    g.getUrl(), g.getToken(), roomName);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), e -> {
            if (e != null) {
                Toast.makeText(requireContext(), e.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
                if (!MeetingClient.isActive()) {
                    NavHostFragment.findNavController(this).popBackStack();
                }
            }
        });

        MeetingClient.setListener(listener);
        render();

        if (MeetingClient.isActive() && roomName.equals(MeetingClient.currentRoom())) {
            return; // quay lại từ Menu/Thiết bị: cuộc gọi đang chạy
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            connect();
        } else {
            audioPermission.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    @Override
    public void onDestroyView() {
        MeetingClient.clearListener(listener);
        if (dialog != null) {
            dialog.dismiss();
            dialog = null;
        }
        if (binding != null) {
            MeetingClient.releaseVideo(binding.participantFeatured.trvMeetingVideo);
        }
        clearTiles(0);
        binding = null;
        super.onDestroyView();
    }

    private void connect() {
        if (viewModel == null || MeetingClient.isActive()) {
            return;
        }
        viewModel.requestGrant(roomName, SessionManager.get().getUserName());
    }

    private void toggleCamera() {
        if (!MeetingClient.isActive()) {
            return;
        }
        if (MeetingClient.isCameraOn()
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            MeetingClient.toggleCamera();
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void toggleShare() {
        if (!MeetingClient.isActive()) {
            return;
        }
        if (MeetingClient.isScreenSharing()) {
            MeetingClient.stopScreenShare();
            return;
        }
        MediaProjectionManager mpm = (MediaProjectionManager) requireContext()
                .getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (mpm != null) {
            screenCapture.launch(mpm.createScreenCaptureIntent());
        }
    }

    private void confirmLeave() {
        if (!MeetingClient.isActive()) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Rời phòng gọi?")
                .setMessage("Bạn sẽ ngắt cuộc gọi với mọi người trong phòng.")
                .setPositiveButton("Rời phòng", (d, w) -> leaveNow())
                .setNegativeButton("Ở lại", null)
                .show();
    }

    private void leaveNow() {
        // Trả renderer trước khi room bị giải phóng.
        if (binding != null) {
            MeetingClient.releaseVideo(binding.participantFeatured.trvMeetingVideo);
        }
        clearTiles(0);
        MeetingClient.leave();
        NavHostFragment.findNavController(this).popBackStack();
    }

    private void render() {
        boolean active = MeetingClient.isActive();
        List<MeetingClient.Person> people = new ArrayList<>(MeetingClient.people());
        // Người đang chia sẻ màn hình lên ô lớn; sort ổn định nên thứ tự còn lại giữ nguyên.
        people.sort((a, b) -> Boolean.compare(b.screenOn, a.screenOn));

        binding.tvMeetingRoomSubtitle.setText(active
                ? "Phòng nhóm · Bạn đang tham gia" : "Đang kết nối…");
        binding.tvMeetingParticipantCount.setText(
                active ? people.size() + " người đang tham gia" : "");
        styleControl(binding.btnMeetingMic, binding.tvMeetingMicLabel,
                MeetingClient.isMicOn(), "Mic", "Mic tắt");
        styleControl(binding.btnMeetingCamera, binding.tvMeetingCameraLabel,
                MeetingClient.isCameraOn(), "Camera", "Camera tắt");
        styleControl(binding.btnMeetingShare, binding.tvMeetingShareLabel,
                MeetingClient.isScreenSharing(), "Dừng chia sẻ", "Chia sẻ");

        View secondary = binding.participantSecondary.getRoot();
        secondary.setVisibility(View.GONE); // ô mẫu của Figma

        View featured = binding.participantFeatured.getRoot();
        if (people.isEmpty()) {
            featured.setVisibility(View.GONE);
            clearTiles(0);
            return;
        }
        featured.setVisibility(View.VISIBLE);
        bindPerson(binding.participantFeatured.tvMeetingParticipantName,
                binding.participantFeatured.tvMeetingParticipantInitials,
                binding.participantFeatured.flMeetingAvatarBox,
                binding.participantFeatured.trvMeetingVideo, featured, people.get(0));

        // Dùng lại các ô đã có (tạo lại mỗi lần đổi trạng thái sẽ nháy hình video).
        ViewGroup container = binding.llParticipantsContainer;
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int gap = (int) (8 * getResources().getDisplayMetrics().density);
        while (tiles.size() < people.size() - 1) {
            S12MeetingParticipant2ItemBinding tile =
                    S12MeetingParticipant2ItemBinding.inflate(inflater, container, false);
            ViewGroup.LayoutParams lp = tile.getRoot().getLayoutParams();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) lp).bottomMargin = gap;
            }
            tile.getRoot().setLayoutParams(lp);
            container.addView(tile.getRoot(), container.indexOfChild(secondary));
            tiles.add(tile);
        }
        clearTiles(people.size() - 1);
        for (int i = 0; i < tiles.size(); i++) {
            S12MeetingParticipant2ItemBinding tile = tiles.get(i);
            bindPerson(tile.tvMeetingParticipantName, tile.tvMeetingParticipantInitials,
                    tile.flMeetingAvatarBox, tile.trvMeetingVideo, tile.getRoot(),
                    people.get(i + 1));
        }
    }

    /** Gỡ các ô thừa từ vị trí {@code keep} trở đi và trả renderer của chúng. */
    private void clearTiles(int keep) {
        while (tiles.size() > keep) {
            S12MeetingParticipant2ItemBinding tile = tiles.remove(tiles.size() - 1);
            MeetingClient.releaseVideo(tile.trvMeetingVideo);
            ViewGroup parent = (ViewGroup) tile.getRoot().getParent();
            if (parent != null) {
                parent.removeView(tile.getRoot());
            }
        }
    }

    /** Nút bật = nền xanh + chữ trắng đậm; nút tắt = nền xám xanh + chữ nhạt. */
    private void styleControl(@NonNull View button, @NonNull TextView label, boolean on,
                              @NonNull String onText, @NonNull String offText) {
        button.setBackgroundResource(on
                ? R.drawable.bg_rectangle_24radius_blue_primary
                : R.drawable.bg_rectangle_24radius_navy_blue);
        label.setText(on ? onText : offText);
        label.setTextColor(on ? 0xFFF5F7FF : 0xFFB8C2E0);
        label.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
    }

    private static void bindPerson(@NonNull TextView nameView, @NonNull TextView initials,
                                   @NonNull View avatarBox, @NonNull TextureViewRenderer video,
                                   @NonNull View tile, @NonNull MeetingClient.Person p) {
        String name = p.name.isEmpty() ? p.identity : p.name;
        nameView.setText((p.local ? name + " (Bạn)" : name)
                + (p.screenOn ? " · đang chia sẻ" : "") + (p.micOn ? "" : " · tắt mic"));
        initials.setVisibility(View.VISIBLE);
        initials.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());

        // Ưu tiên màn hình chia sẻ; không có thì camera; không có nữa thì chữ cái đầu.
        boolean hasVideo = MeetingClient.bindVideo(video, p.identity);
        video.setVisibility(hasVideo ? View.VISIBLE : View.GONE);
        avatarBox.setVisibility(hasVideo ? View.GONE : View.VISIBLE);
        tile.setAlpha(p.speaking ? 1f : 0.85f);
    }

    private void showMenu(@NonNull View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(0, 1, 0, "Thành viên");
        menu.getMenu().add(0, 2, 1, "Thiết bị");
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                showParticipants();
            } else {
                NavRoutes.navigate(NavHostFragment.findNavController(this),
                        R.id.cl_meeting_devices_root);
            }
            return true;
        });
        menu.show();
    }

    private void showParticipants() {
        List<MeetingClient.Person> people = MeetingClient.people();
        if (people.isEmpty()) {
            Toast.makeText(requireContext(), "Bạn chưa ở trong cuộc gọi",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String[] rows = new String[people.size()];
        for (int i = 0; i < rows.length; i++) {
            MeetingClient.Person p = people.get(i);
            String name = p.name.isEmpty() ? p.identity : p.name;
            rows[i] = (p.local ? name + " (Bạn)" : name) + (p.micOn ? "" : " · tắt mic");
        }
        dialog = new AlertDialog.Builder(requireContext())
                .setTitle(rows.length + " người trong cuộc gọi")
                .setItems(rows, null)
                .setPositiveButton("Đóng", null)
                .show();
    }
}
