package com.doan.studyy.core.navigation;

import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavGraph;
import androidx.navigation.NavOptions;

import com.doan.studyy.R;

/**
 * Điều hướng tới màn hình nằm ở **nested graph khác**.
 *
 * <h3>Vấn đề</h3>
 * <p>{@code NavController.navigate(destId)} không tìm thấy đích đến khi đích đến
 * nằm trong nested graph anh em. Đọc source của Navigation
 * ({@code NavGraphImpl.findNodeComprehensive}):
 *
 * <pre>
 * var destination = nodes[resId]      // 1. con trực tiếp của graph hiện tại
 * if (searchChildren) { ... }         // 2. navigate(resId) truyền false
 * return destination ?: graph.parent?.findNodeComprehensive(...)  // 3. chỉ đi LÊN
 * </pre>
 *
 * <p>Ví dụ từ {@code cl_home_root} (trong {@code home_nav}) không tới được
 * {@code cl_studyout_timing_root} (trong {@code studyout_nav}): {@code home_nav}
 * không chứa nó, và graph cha {@code main_nav} cũng không chứa nó (nó nằm bên
 * trong graph con). Kết quả là ném {@code IllegalArgumentException: Navigation
 * action/destination ... cannot be found from the current destination}.
 *
 * <h3>Cách xử lý</h3>
 * <p>Đi qua graph chủ của đích đến. {@code main_nav} chứa {@code studyout_nav}
 * nên {@code navigate(studyout_nav)} tìm thấy (bước 3 ở trên), rồi từ trong
 * {@code studyout_nav} navigate tiếp tới màn hình cụ thể. Không phải thêm action
 * hay deep link cho từng route, nên mọi route trong {@code screen_registry.json}
 * vẫn dùng nguyên.
 */
public final class NavRoutes {

    private NavRoutes() {
    }

    /**
     * Bỏ **toàn bộ** back stack (kể cả trang chủ). Dùng khi đăng xuất hoặc hết
     * phiên: popUpTo {@code auth_nav} chỉ bỏ nhánh auth, trang chủ ở dưới vẫn
     * còn nên Back sẽ quay lại giao diện đã đăng nhập.
     */
    @NonNull
    public static NavOptions clearAll() {
        return new NavOptions.Builder()
                .setPopUpTo(R.id.main_nav, true)
                .build();
    }

    /** Như {@link #navigate(NavController, int, NavOptions)} không kèm options. */
    public static boolean navigate(@NonNull NavController controller, @IdRes int destId) {
        return navigate(controller, destId, null);
    }

    /**
     * Chuyển tab: tới {@code destId} và **bỏ sạch back stack cũ**.
     *
     * <p>Bấm qua lại giữa 4 tab mà không pop thì mỗi lần bấm lại chồng thêm một
     * màn hình, phím Back phải bấm nhiều lần mới thoát được app. Dùng
     * {@code popUpTo(graph goc, inclusive = false)} để back stack luôn chỉ còn
     * đúng một màn hình tab.
     *
     * @return {@code false} nếu không tìm thấy {@code destId}
     */
    public static boolean navigateToTab(
            @NonNull NavController controller,
            @IdRes int destId
    ) {

        NavDestination target = findDeep(controller.getGraph(), destId);

        if (target == null) {
            return false;
        }

        NavGraph owner = target.getParent();

        if (owner == null) {
            return navigate(controller, destId);
        }

        // Bỏ toàn bộ nested graph của tab cũ (không inclusive: giữ lại màn hình
        // gốc của main_nav để Back còn chỗ để thoát).
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(owner.getId(), false)
                .setLaunchSingleTop(true)
                .build();

        return navigate(controller, destId, options);
    }

    /**
     * Đi tới {@code destId}, kể cả khi nó nằm ở nested graph khác.
     *
     * @param options áp dụng cho bước cuối cùng (tới màn hình đích), ví dụ
     *                {@code popUpTo(current, inclusive)} để Back không quay lại
     *                màn hình vừa qua
     * @return {@code false} nếu không tìm thấy đích đến trong toàn bộ graph —
     *         khi đó không navigate gì để tránh crash
     */
    public static boolean navigate(
            @NonNull NavController controller,
            @IdRes int destId,
            @Nullable NavOptions options
    ) {
        return navigate(controller, destId, options, null);
    }

    /**
     * Như {@link #navigate(NavController, int, NavOptions)} nhưng có thêm
     * {@code args}.
     *
     * <p>Argument được gắn ở **bước cuối cùng** — bước thực sự tạo ra màn hình
     * đích. Gắn cho bước "vào graph chủ" là sai: đó là graph, không phải
     * fragment nhận argument.
     */
    public static boolean navigate(
            @NonNull NavController controller,
            @IdRes int destId,
            @Nullable NavOptions options,
            @Nullable Bundle args
    ) {

        NavDestination target = findDeep(controller.getGraph(), destId);

        if (target == null) {
            return false;
        }

        NavDestination current = controller.getCurrentDestination();

        // Cùng tầm với màn hình hiện tại (cùng graph, hoặc graph con của nó):
        // để Navigation làm việc, giữ nguyên options người gọi đưa vào.
        if (current != null && isReachableFrom(current, destId)) {
            controller.navigate(destId, args, options);
            return true;
        }

        NavGraph owner = target.getParent();

        if (owner == null) {
            return false;
        }

        return enterAndRoute(controller, owner, destId, options, args);
    }

    /**
     * Ra khỏi một nested graph và đi tới {@code destId} ở graph khác.
     *
     * <p>Dùng khi kết thúc luồng học ngoài app: phải bỏ **toàn bộ**
     * {@code studyout_nav} khỏi back stack, nếu không Back từ trang chủ sẽ quay
     * lại màn hình đang học.
     *
     * @param popUpToGraphId graph cần bỏ (ví dụ {@code studyout_nav})
     */
    public static boolean exitTo(
            @NonNull NavController controller,
            @IdRes int destId,
            @IdRes int popUpToGraphId
    ) {

        // Bỏ cả nested graph. Sau bước này back stack kết thúc ở màn hình bên
        // dưới (thường là trang chủ) hoặc rỗng nếu mở app thẳng vào luồng này.
        controller.popBackStack(popUpToGraphId, true);

        NavDestination current = controller.getCurrentDestination();

        // Đã về đúng đích đến (trường hợp thường gặp: trang chủ nằm ngay dưới).
        if (current != null && current.getId() == destId) {
            return true;
        }

        return navigate(controller, destId);
    }

    /**
     * Vào graph {@code owner} rồi tới {@code destId} trong đó, áp dụng
     * {@code options} ở bước cuối.
     *
     * <p>Nếu {@code destId} chính là start destination của graph thì chỉ cần
     * một bước — navigate thẳng vào graph — và {@code options} (kể cả
     * {@code popUpTo}) được áp dụng luôn, nên Back vẫn đúng.
     */
    private static boolean enterAndRoute(
            @NonNull NavController controller,
            @NonNull NavGraph owner,
            @IdRes int destId,
            @Nullable NavOptions options,
            @Nullable Bundle args
    ) {

        if (owner.getStartDestinationId() == destId) {
            // Vào graph = tới đúng màn hình đích. Một bước, options dùng nguyên.
            controller.navigate(owner.getId(), args, options);
            return true;
        }

        // Graph start destination khác đích đến: phải hai bước. Bước 1 vào graph
        // không hiệu ứng hình ảnh (chi tiết kỹ thuật), bước 2 thay start
        // destination bằng màn hình đích.
        controller.navigate(owner.getId(), null, silent(owner.getId()));

        controller.navigate(
                destId,
                args,
                options != null ? options : silent(owner.getStartDestinationId())
        );

        return true;
    }

    /**
     * Đích đến có nằm trong tầm với {@code current} không — dùng lại đúng logic
     * của {@code NavController.findDestination}: từ graph của màn hình hiện tại
     * đi lên các graph cha.
     */
    private static boolean isReachableFrom(@NonNull NavDestination current, @IdRes int destId) {

        NavGraph graph = current instanceof NavGraph
                ? (NavGraph) current
                : current.getParent();

        return graph != null && graph.findNode(destId) != null;
    }

    /** Tìm đích đến trong toàn bộ cây graph (không chỉ graph hiện tại). */
    @Nullable
    private static NavDestination findDeep(@Nullable NavGraph graph, @IdRes int destId) {

        if (graph == null) {
            return null;
        }

        NavDestination direct = graph.findNode(destId);

        if (direct != null) {
            return direct;
        }

        for (NavDestination child : graph) {
            if (child instanceof NavGraph) {
                NavDestination found = findDeep((NavGraph) child, destId);
                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    /**
     * NavOptions cho bước kỹ thuật "vào graph chủ": pop chính graph đó (nếu đã
     * có trên back stack) để không sinh bản sao, và tắt animation để người dùng
     * không thấy hai lần chuyển màn hình.
     */
    @NonNull
    private static NavOptions silent(@IdRes int popUpToId) {

        return new NavOptions.Builder()
                .setPopUpTo(popUpToId, true)
                .setLaunchSingleTop(true)
                .setEnterAnim(0)
                .setExitAnim(0)
                .setPopEnterAnim(0)
                .setPopExitAnim(0)
                .build();
    }
}
