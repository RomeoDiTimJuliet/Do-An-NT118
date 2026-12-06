package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.core.base.BaseViewModel;

public abstract class TestViewModel extends BaseViewModel {

    protected final Application application;

    public TestViewModel(@NonNull Application application) {
        super();
        this.application = application;
    }

    public static class Factory implements ViewModelProvider.Factory {
        private final Application application;

        public Factory(@NonNull Application application) {
            this.application = application;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            try {
                return modelClass.getConstructor(Application.class).newInstance(application);
            } catch (Exception e) {
                throw new RuntimeException("Cannot create an instance of " + modelClass, e);
            }
        }
    }
}
