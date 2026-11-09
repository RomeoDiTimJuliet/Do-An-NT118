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

        // Xac dinh man hinh cua **chinh fragment nay**, khong phai man hinh
        // dang duoc dieu huong.
        //
        // Truoc day doan nay doc navController.getCurrentDestination(). Khi Back
        // (pop back stack), FragmentManager tao lai view cua fragment bi lo ra
        // TRUOC khi NavController cap nhat destination hien tai — nen
        // getCurrentDestination() van tra ve man hinh vua roi. Ket qua: fragment
        // A inflate layout cua man hinh B, roi binding cua A nem
        // "Missing required view with ID" va app thoat.
        //
        // Tim theo class cua fragment la thong tin bat bien: destination nao
        // khai bao class nay thi do la man hinh cua no.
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
                // Khong dung controller.navigate(destID) truc tiep: route trong
                // screen_registry.json co the tro sang nested graph khac
                // (home_nav -> studyout_nav / statistics_nav), va navigate(resId)
                // khong tim thay dich den o graph anh em — se crash.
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
    }

    /**
     * Tim destination khai bao {@code className} trong toan bo cay graph.
     *
     * <p>Duyet ca nested graph: man hinh co the nam sau hai cap graph con.
     * Khong dung {@link NavController#getCurrentDestination()} vi ham do chi
     * phan anh man hinh dang duoc dieu huong, khong phan anh fragment nao dang
     * duoc tao view.
     *
     * @return null neu khong graph nao khai bao class nay (vi du fragment duoc
     *         them bang {@code FragmentTransaction} truc tiep)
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