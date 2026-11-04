package com.doan.studyy;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.navigation.ScreenNavigator;
import com.doan.studyy.core.navigation.ScreenRegistry;

public class MainActivity extends AppCompatActivity {

    private static ScreenRegistry registry;
    private static ScreenNavigator navigator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        //load the screen registry first so we can take
        //all of the information about the whole screens which is called spec
        //defined in com.doan.studyy/core/navigation/ScreenRegistry
        ScreenRegistry registry = ScreenRegistry.load(this);


    }
}
