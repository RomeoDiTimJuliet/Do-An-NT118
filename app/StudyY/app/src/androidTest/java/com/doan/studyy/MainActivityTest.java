package com.doan.studyy;

import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MainActivityTest {

    @Test
    public void testNavigationStartDestination_whenLoggedOut() {
        // Giả lập khởi động MainActivity
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                // Tìm NavController
                NavHostFragment navHost = (NavHostFragment) activity.getSupportFragmentManager().findFragmentById(R.id.nav_host);
                Assert.assertNotNull(navHost);
                
                NavController navController = navHost.getNavController();
                
                // Do hiện tại bạn đang để hardcode `boolean loggedIn = false;` trong MainActivity
                // Nên start destination khi khởi chạy phải là auth_nav
                int currentDestinationId = navController.getCurrentDestination().getId();
                
                // Kiểm tra xem màn hình hiện tại có đúng là màn hình Auth (Login/Register) không
                Assert.assertEquals(R.id.auth_nav, currentDestinationId);
            });
        }
    }
}
