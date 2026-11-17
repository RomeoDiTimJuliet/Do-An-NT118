package com.doan.studyy.features.group.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.group.data.GroupSampleData;

/**
 * Màn hình "Chi tiết nhóm" (module 5).
 *
 * <p>Phần lớn chỉ hiển thị layout và nối route khai báo trong
 * {@code assets/screen_registry.json} — chưa có API backend nên dữ liệu là mẫu
 * tĩnh. Hai nút ở màn này cần hành vi thật vì thiết kế Figma không khai báo
 * route điều hướng cho chúng:
 *
 * <ul>
 *   <li><b>"Chia sẻ nhóm"</b> (tag {@code 422:1405}) — phụ đề ghi "Sao chép
 *       liên kết hoặc chia sẻ". Figma không có route cho node này; trước đây app
 *       map sang màn phòng gọi, nên bấm vào lại nhảy vào cuộc gọi. Nay sao chép
 *       liên kết nhóm vào clipboard đúng như phụ đề.</li>
 *   <li><b>"Rời nhóm"</b> (tag {@code 422:1411}) — Figma trỏ tới màn "Xóa nhóm"
 *       ({@code 422:3182}), nhưng bản thiết kế màn đó chỉ có header và thanh
 *       điều hướng, không có nội dung xác nhận nào. Nay hỏi lại bằng hộp thoại
 *       rồi mới rời, tránh việc bấm một lần là mất nhóm luôn.</li>
 * </ul>
 */
public final class GroupDetailsFragment extends BaseScreenFragment {

    /** Tiền tố liên kết mời vào nhóm. Backend chưa có endpoint mời nhóm. */
    private static final String INVITE_LINK_PREFIX = "https://studyy.app/join/";

    public GroupDetailsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        GroupSampleData.Group group = GroupSampleData.current();
        ((TextView) view.findViewById(R.id.tv_group_name)).setText(group.name);
        ((TextView) view.findViewById(R.id.tv_group_description)).setText(
                group.description + " (" + group.members() + "/" + group.max + " thành viên)");

        bindShare(view);
        bindLeave(view);
        bindJoin(view, group);
    }

    /** Nhóm chưa tham gia thì hiện "Tham gia", đã tham gia thì hiện "Rời nhóm". */
    private void bindJoin(@NonNull View view, @NonNull GroupSampleData.Group group) {

        View join = view.findViewById(R.id.btn_group_join);
        View leave = view.findViewById(R.id.btn_group_leave);

        if (join == null || leave == null) {
            return;
        }

        join.setVisibility(group.isJoined() ? View.GONE : View.VISIBLE);
        leave.setVisibility(group.isJoined() ? View.VISIBLE : View.GONE);

        join.setOnClickListener(v -> {
            androidx.navigation.NavController controller =
                    androidx.navigation.fragment.NavHostFragment.findNavController(this);
            if (group.hasPassword) {
                com.doan.studyy.core.navigation.NavRoutes.navigate(
                        controller, R.id.cl_group_join_pass_root);
            } else if (group.join()) {
                Toast.makeText(requireContext(), "Đã tham gia nhóm", Toast.LENGTH_SHORT).show();
                bindJoin(view, group);
            } else {
                Toast.makeText(requireContext(), "Nhóm đã đầy", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * "Chia sẻ nhóm" — sao chép liên kết mời vào clipboard.
     *
     * <p>Mã nhóm lấy từ tên nhóm đang hiển thị vì chưa có API trả về id nhóm
     * thật. Khi module nhóm có backend, thay bằng id từ server.
     */
    private void bindShare(@NonNull View view) {

        View share = view.findViewById(R.id.btn_group_share);

        if (share == null) {
            return;
        }

        share.setOnClickListener(v -> {

            Context context = requireContext();

            String groupName = "";
            View nameView = view.findViewById(R.id.tv_group_name);

            if (nameView instanceof TextView) {
                groupName = ((TextView) nameView).getText().toString().trim();
            }

            String link = INVITE_LINK_PREFIX + slugOf(groupName);

            ClipboardManager clipboard =
                    (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);

            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("StudyY", link));
            }

            Toast.makeText(
                    context,
                    "Đã sao chép liên kết tham gia nhóm",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }

    /**
     * "Rời nhóm" — xác nhận rồi mới quay về danh sách nhóm.
     *
     * <p>Không dùng route của {@code BaseScreenFragment} cho nút này: nếu để
     * route, người dùng bấm là bị đẩy về danh sách ngay mà không hiểu vừa xảy ra
     * chuyện gì. Đặt listener riêng đè lên route đã gắn.
     */
    private void bindLeave(@NonNull View view) {

        View leave = view.findViewById(R.id.btn_group_leave);

        if (leave == null) {
            return;
        }

        leave.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Rời nhóm")
                .setMessage("Bạn có chắc muốn rời khỏi nhóm này?")
                .setNegativeButton("Ở lại", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Rời nhóm", (dialog, which) -> {
                    dialog.dismiss();
                    GroupSampleData.current().leave();
                    androidx.navigation.NavController controller =
                            androidx.navigation.fragment.NavHostFragment.findNavController(this);
                    com.doan.studyy.core.navigation.NavRoutes.navigate(
                            controller, R.id.cl_group_rooms_root);
                })
                .show());
    }

    /** Chuyển tên nhóm thành đoạn dùng được trong URL. */
    @NonNull
    private static String slugOf(@NonNull String name) {

        if (name.isEmpty()) {
            return "nhom";
        }

        String slug = name.toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("\\s+", "-");

        return slug.isEmpty() ? "nhom" : slug;
    }
}