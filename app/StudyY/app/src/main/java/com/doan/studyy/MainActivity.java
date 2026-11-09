package com.doan.studyy;

import android.annotation.SuppressLint;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.NavGraph;
import androidx.navigation.NavInflater;

import com.doan.studyy.core.navigation.ScreenNavigator;
import com.doan.studyy.core.navigation.ScreenRegistry;
import com.doan.studyy.features.splash.SplashScreenController;

public class MainActivity extends AppCompatActivity {

    private static ScreenRegistry registry;
    private static ScreenNavigator navigator;

    private SplashScreenController splashScreenController;

    @SuppressLint("ResourceType")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Include and initialize the splash screen controller
        splashScreenController = new SplashScreenController(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            if (splashScreenController != null) {
                splashScreenController.onApplyWindowInsets(systemBars);
            }
            return insets;
        });

        // Setup and start splash screen animation
        splashScreenController.setup(savedInstanceState);

        //load the screen registry first so we can take
        //all of the information about the whole screens which is called spec
        //defined in com.doan.studyy/core/navigation/ScreenRegistry
        ScreenRegistry registry = ScreenRegistry.load(this);

        //create a navhostfragment to host the fragments
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host);

        //we would create a navcontroller on this class directly
        if(host != null) {
            NavController mainNav = host.getNavController();

            // Gan thanh dieu huong duoi TRUOC khi dat graph: listener duoc goi
            // ngay khi graph duoc dat, nho vay trang thai hien/an dung ngay tu
            // man hinh dau tien chu khong phai cho den lan chuyen man hinh sau.
            ScreenNavigator.bind(this, mainNav);

            if(savedInstanceState == null) {
                NavInflater inflater = mainNav.getNavInflater();
                NavGraph graph = inflater.inflate(R.navigation.main_nav);
                //Boolean loggedIn = checkLoginStatus();
                boolean loggedIn = false;
                if (loggedIn) {
                    android.util.Log.d("NAV_TEST", "User logged in. Navigating to HOME");
                    graph.setStartDestination(R.id.home_nav);
                } else {
                    android.util.Log.d("NAV_TEST", "User not logged in. Navigating to AUTH");
                    graph.setStartDestination(R.id.auth_nav);
                }
                mainNav.setGraph(graph);
            }
        }
        else {
            android.util.Log.d("NAV_TEST", "NavHostFragment not found");
            throw new IllegalStateException(
                    "NavHostFragment not found"
            );
        }
    }

    @Override
    protected void onDestroy() {
        if (splashScreenController != null) {
            splashScreenController.destroy();
        }
        super.onDestroy();
    }
}
