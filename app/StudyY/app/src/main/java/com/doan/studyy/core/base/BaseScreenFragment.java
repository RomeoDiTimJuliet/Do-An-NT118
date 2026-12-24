package com.doan.studyy.core.base;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavGraph;
import androidx.navigation.fragment.FragmentNavigator;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.navigation.ScreenRegistry;
import com.doan.studyy.data.local.pref.SessionManager;

import java.util.HashMap;
import java.util.Map;

//The special superclass serves the mechanism to automatically load layout
//according to screenId and automatically save/restore input form state
//(native_screen_state).

public class BaseScreenFragment extends Fragment {

    private final Map<Integer, Integer> layoutMap = new HashMap<>();
    protected ScreenRegistry.spec screenSpec;

    public BaseScreenFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        NavController navController = NavHostFragment.findNavController(this);

        // Xác định màn hình của **chính fragment này**, không phải màn hình
        // đang được điều hướng.
        //
        // Trước đây đoạn này đọc navController.getCurrentDestination(). Khi Back
        // (pop back stack), FragmentManager tạo lại view của fragment bị lộ ra
        // TRƯỚC khi NavController cập nhật destination hiện tại — nên
        // getCurrentDestination() vẫn trả về màn hình vừa rời. Kết quả: fragment
        // A inflate layout của màn hình B, rồi binding của A ném
        // "Missing required view with ID" và app thoát.
        //
        // Tìm theo class của fragment là thông tin bất biến: destination nào
        // khai báo class này thì đó là màn hình của nó.
        NavDestination self = findDestinationForClass(
                navController.getGraph(), getClass().getName());

        int destinationId = self != null
                ? self.getId()
                : navController.getCurrentDestination().getId();

        String destName = getResources().getResourceEntryName(destinationId);
        screenSpec = ScreenRegistry.get(destName);

        if (screenSpec != null && screenSpec.layout != null) {
            @SuppressLint("DiscouragedApi")
            int layoutId = getResources().getIdentifier(
                    screenSpec.layout, 
                    "layout", 
                    requireContext().getPackageName()
            );

            if (layoutId != 0) {
                return inflater.inflate(layoutId, container, false);
            }
        }
        assert screenSpec != null;
        throw new IllegalArgumentException(
                screenSpec.layout + "NOT FOUND"
        );
    }

    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController controller = NavHostFragment.findNavController(this);
        String pkg = requireContext().getPackageName();

        //handle if the button back is touched
        View btnBack = view.findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> controller.popBackStack());
        }

        //handle click on navigate to other screens
        View.OnClickListener listener = v -> {
            Integer destID = layoutMap.get(v.getId());
            if (destID != null && destID != 0) {
                // Không dùng controller.navigate(destID) trực tiếp: route trong
                // screen_registry.json có thể trỏ sang nested graph khác
                // (home_nav -> studyout_nav / statistics_nav), và navigate(resId)
                // không tìm thấy đích đến ở graph anh em — sẽ crash.
                NavRoutes.navigate(controller, destID);
            }
        };

        //add the routes to Map
        for (ScreenRegistry.route i : screenSpec.routes) {
            if (!i.action.equals("navigate"))
                continue;
            @SuppressLint("DiscouragedApi")
            Integer btnID = getResources().getIdentifier(i.view, "id", pkg);
            @SuppressLint("DiscouragedApi")
            Integer destID = getResources().getIdentifier(i.target, "id", pkg);

            View btn = view.findViewById(btnID);
            if (btn != null && destID != 0) {
                layoutMap.put(btnID, destID);
                btn.setOnClickListener(listener);
            }
        }

        bindAvatar(view);
    }

    /**
     * Điền chữ viết tắt vào ô avatar ở header, nếu màn hình có ô đó.
     *
     * <p>Mỗi tab có một ô avatar tròn ở góc phải header, nhưng id do Figma đặt
     * khác nhau ở từng layout ({@code tv_flashcard_avatar_text},
     * {@code btn_group_avatar}, {@code node_422_986}...). Chữ trong layout chỉ
     * là dữ liệu mẫu, nên trước đây các tab vẫn hiện "DN" dù người dùng tên khác.
     *
     * <p>Đọc từ {@link SessionManager} (đã được {@code AuthRepository} ghi mỗi
     * khi server trả hồ sơ) thay vì gọi API: mở tab nào cũng có avatar đúng ngay,
     * không phát sinh request.
     */
    private void bindAvatar(@NonNull View view) {

        String initials = SessionManager.get().getUserInitials();

        View initialsView = view.findViewById(R.id.tv_auth_avatar_initials);
        if (initialsView instanceof android.widget.TextView && initials != null && !initials.isEmpty()) {
            ((android.widget.TextView) initialsView).setText(initials);
        }

        // Có ảnh tải lên thì hiện ảnh thay cho chữ cái (không có thì AvatarLoader giữ nguyên chữ cái).
        View image = view.findViewById(R.id.iv_avatar_image);
        if (image instanceof android.widget.ImageView) {
            com.doan.studyy.features.auth.data.AvatarLoader.bind(
                    (android.widget.ImageView) image, initialsView, SessionManager.get().getUserId());
        }
    }

    /**
     * Tìm destination khai báo {@code className} trong toàn bộ cây graph.
     *
     * <p>Duyệt cả nested graph: màn hình có thể nằm sau hai cấp graph con.
     * Không dùng {@link NavController#getCurrentDestination()} vì hàm đó chỉ
     * phản ánh màn hình đang được điều hướng, không phản ánh fragment nào đang
     * được tạo view.
     *
     * @return null nếu không graph nào khai báo class này (ví dụ fragment được
     *         thêm bằng {@code FragmentTransaction} trực tiếp)
     */
    @Nullable
    private static NavDestination findDestinationForClass(
            @Nullable NavGraph graph,
            @NonNull String className
    ) {

        if (graph == null) {
            return null;
        }

        for (NavDestination child : graph) {

            if (child instanceof NavGraph) {
                NavDestination found = findDestinationForClass((NavGraph) child, className);
                if (found != null) {
                    return found;
                }
                continue;
            }

            if (child instanceof FragmentNavigator.Destination
                    && className.equals(
                            ((FragmentNavigator.Destination) child).getClassName())) {
                return child;
            }
        }

        return null;
    }
}