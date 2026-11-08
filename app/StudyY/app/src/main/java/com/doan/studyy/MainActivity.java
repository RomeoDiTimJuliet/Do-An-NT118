package com.doan.studyy;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;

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

public class MainActivity extends AppCompatActivity {

    private static ScreenRegistry registry;
    private static ScreenNavigator navigator;

    @SuppressLint("ResourceType")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        //handle to show the navigation bar at specific screens.
        View bottomNav = findViewById(R.id.bottom_navigation);

        //load the screen registry first so we can take
        //all of the information about the whole screens which is called spec
        //defined in com.doan.studyy/core/navigation/ScreenRegistry
        ScreenRegistry registry = ScreenRegistry.load(this);

        //create a navhostfragment to host the fragments
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host);

        //we would create a navcontroller on this class directly
        if(host != null) {
            NavController mainNav = host.getNavController();

            mainNav.addOnDestinationChangedListener((controller, destination, arguments) -> {
                int id = destination.getId();
                if (id == R.id.cl_home_root || id == R.id.cl_flashcard_lib_root
                        || id == R.id.screen_root_422_983 || id == R.id.cl_group_rooms_root) {
                    bottomNav.setVisibility(View.VISIBLE);
                } else {
                    bottomNav.setVisibility(View.GONE);
                }
            });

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
}
