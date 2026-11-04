package com.doan.studyy.core.base;

import androidx.lifecycle.ViewModel;

//The parent class for all ViewModel, manages the cancellation of network tasks
//when the screen is closed(onCleared()), manages LiveData loading and error states

public abstract class BaseViewModel extends ViewModel {

    public BaseViewModel() {
    }
}
