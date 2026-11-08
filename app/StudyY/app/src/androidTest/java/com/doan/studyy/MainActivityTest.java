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
        // Gia lap khoi dong MainActivity
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                // Tim NavController
                NavHostFragment navHost = (NavHostFragment) activity.getSupportFragmentManager().findFragmentById(R.id.nav_host);
                Assert.assertNotNull(navHost);
                
                NavController navController = navHost.getNavController();
                
                // Do hien tai ban dang de hardcode `boolean loggedIn = false;` trong MainActivity
                // Nen start destination khi khoi chay phai la auth_nav
                int currentDestinationId = navController.getCurrentDestination().getId();
                
                // Kiem tra xem man hinh hien tai co dung la man hinh Auth (Login/Register) khong
                Assert.assertEquals(R.id.auth_nav, currentDestinationId);
            });
        }
    }
}
