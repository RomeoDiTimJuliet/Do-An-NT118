package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Man hinh "Tam dung / Roi app": nguoi dung vua nhac may len.
 *
 * <p>Dong ho dung yen o so giay server da chot; up lai may thi tiep tuc.
 */
public final class PauseViewModel extends StudyViewModel {

    public PauseViewModel() {
        super();
    }

    PauseViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }
}
