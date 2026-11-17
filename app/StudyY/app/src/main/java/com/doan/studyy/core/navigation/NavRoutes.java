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
 * Dieu huong toi man hinh nam o **nested graph khac**.
 *
 * <h3>Van de</h3>
 * <p>{@code NavController.navigate(destId)} khong tim thay dich den khi dich den
 * nam trong nested graph anh em. Doc source cua Navigation
 * ({@code NavGraphImpl.findNodeComprehensive}):
 *
 * <pre>
 * var destination = nodes[resId]      // 1. con truc tiep cua graph hien tai
 * if (searchChildren) { ... }         // 2. navigate(resId) truyen false
 * return destination ?: graph.parent?.findNodeComprehensive(...)  // 3. chi di LEN
 * </pre>
 *
 * <p>Vi du tu {@code cl_home_root} (trong {@code home_nav}) khong toi duoc
 * {@code cl_studyout_timing_root} (trong {@code studyout_nav}): {@code home_nav}
 * khong chua no, va graph cha {@code main_nav} cung khong chua no (no nam ben
 * trong graph con). Ket qua la nem {@code IllegalArgumentException: Navigation
 * action/destination ... cannot be found from the current destination}.
 *
 * <h3>Cach xu ly</h3>
 * <p>Di qua graph chu cua dich den. {@code main_nav} chua {@code studyout_nav}
 * nen {@code navigate(studyout_nav)} tim thay (buoc 3 o tren), roi tu trong
 * {@code studyout_nav} navigate tiep toi man hinh cu the. Khong phai them action
 * hay deep link cho tung route, nen moi route trong {@code screen_registry.json}
 * van dung nguyen.
 */
public final class NavRoutes {

    private NavRoutes() {
    }

    /**
     * Bo **toan bo** back stack (ke ca trang chu). Dung khi dang xuat hoac het
     * phien: popUpTo {@code auth_nav} chi bo nhanh auth, trang chu o duoi van
     * con nen Back se quay lai giao dien da dang nhap.
     */
    @NonNull
    public static NavOptions clearAll() {
        return new NavOptions.Builder()
                .setPopUpTo(R.id.main_nav, true)
                .build();
    }

    /** Nhu {@link #navigate(NavController, int, NavOptions)} khong kem options. */
    public static boolean navigate(@NonNull NavController controller, @IdRes int destId) {
        return navigate(controller, destId, null);
    }

    /**
     * Chuyen tab: toi {@code destId} va **bo sach back stack cu**.
     *
     * <p>Bam qua lai giua 4 tab ma khong pop thi moi lan bam lai chong them mot
     * man hinh, phim Back phai bam nhieu lan moi thoat duoc app. Dung
     * {@code popUpTo(graph goc, inclusive = false)} de back stack luon chi con
     * dung mot man hinh tab.
     *
     * @return {@code false} neu khong tim thay {@code destId}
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

        // Bo toan bo nested graph cua tab cu (khong inclusive: giu lai man hinh
        // goc cua main_nav de Back con cho de thoat).
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(owner.getId(), false)
                .setLaunchSingleTop(true)
                .build();

        return navigate(controller, destId, options);
    }

    /**
     * Di toi {@code destId}, ke ca khi no nam o nested graph khac.
     *
     * @param options ap dung cho buoc cuoi cung (toi man hinh dich), vi du
     *                {@code popUpTo(current, inclusive)} de Back khong quay lai
     *                man hinh vua qua
     * @return {@code false} neu khong tim thay dich den trong toan bo graph —
     *         khi do khong navigate gi de tranh crash
     */
    public static boolean navigate(
            @NonNull NavController controller,
            @IdRes int destId,
            @Nullable NavOptions options
    ) {
        return navigate(controller, destId, options, null);
    }

    /**
     * Nhu {@link #navigate(NavController, int, NavOptions)} nhung co them
     * {@code args}.
     *
     * <p>Argument duoc gan o **buoc cuoi cung** — buoc thuc su tao ra man hinh
     * dich. Gan cho buoc "vao graph chu" la sai: do la graph, khong phai
     * fragment nhan argument.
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

        // Cung tam voi man hinh hien tai (cung graph, hoac graph con cua no):
        // de Navigation lam viec, giu nguyen options nguoi goi dua vao.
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
     * Ra khoi mot nested graph va di toi {@code destId} o graph khac.
     *
     * <p>Dung khi ket thuc luong hoc ngoai app: phai bo **toan bo**
     * {@code studyout_nav} khoi back stack, neu khong Back tu trang chu se quay
     * lai man hinh dang hoc.
     *
     * @param popUpToGraphId graph can bo (vi du {@code studyout_nav})
     */
    public static boolean exitTo(
            @NonNull NavController controller,
            @IdRes int destId,
            @IdRes int popUpToGraphId
    ) {

        // Bo ca nested graph. Sau buoc nay back stack ket thuc o man hinh ben
        // duoi (thuong la trang chu) hoac rong neu mo app thang vao luong nay.
        controller.popBackStack(popUpToGraphId, true);

        NavDestination current = controller.getCurrentDestination();

        // Da ve dung dich den (truong hop thuong gap: trang chu nam ngay duoi).
        if (current != null && current.getId() == destId) {
            return true;
        }

        return navigate(controller, destId);
    }

    /**
     * Vao graph {@code owner} roi toi {@code destId} trong do, ap dung
     * {@code options} o buoc cuoi.
     *
     * <p>Neu {@code destId} chinh la start destination cua graph thi chi can
     * mot buoc — navigate thang vao graph — va {@code options} (ke ca
     * {@code popUpTo}) duoc ap dung luon, nen Back van dung.
     */
    private static boolean enterAndRoute(
            @NonNull NavController controller,
            @NonNull NavGraph owner,
            @IdRes int destId,
            @Nullable NavOptions options,
            @Nullable Bundle args
    ) {

        if (owner.getStartDestinationId() == destId) {
            // Vao graph = toi dung man hinh dich. Mot buoc, options dung nguyen.
            controller.navigate(owner.getId(), args, options);
            return true;
        }

        // Graph start destination khac dich den: phai hai buoc. Buoc 1 vao graph
        // khong hieu ung hinh anh (chi tiet ky thuat), buoc 2 thay start
        // destination bang man hinh dich.
        controller.navigate(owner.getId(), null, silent(owner.getId()));

        controller.navigate(
                destId,
                args,
                options != null ? options : silent(owner.getStartDestinationId())
        );

        return true;
    }

    /**
     * Dich den co nam trong tam voi {@code current} khong — dung lai dung logic
     * cua {@code NavController.findDestination}: tu graph cua man hinh hien tai
     * di len cac graph cha.
     */
    private static boolean isReachableFrom(@NonNull NavDestination current, @IdRes int destId) {

        NavGraph graph = current instanceof NavGraph
                ? (NavGraph) current
                : current.getParent();

        return graph != null && graph.findNode(destId) != null;
    }

    /** Tim dich den trong toan bo cay graph (khong chi graph hien tai). */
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
     * NavOptions cho buoc ky thuat "vao graph chu": pop chinh graph do (neu da
     * co tren back stack) de khong sinh ban sao, va tat animation de nguoi dung
     * khong thay hai lan chuyen man hinh.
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
