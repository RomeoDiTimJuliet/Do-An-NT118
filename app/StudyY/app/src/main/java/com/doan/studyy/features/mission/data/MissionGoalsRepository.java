package com.doan.studyy.features.mission.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.body.StudyGoalBody;
import com.doan.studyy.core.network.body.UpdateStudyGoalBody;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.data.model.StudyGoalWeekDay;

import java.util.List;

/** Nguồn dữ liệu mục tiêu học tập: gọi {@code /study-goals} qua auth proxy. */
public class MissionGoalsRepository extends MissionRepository {

    public MissionGoalsRepository() {
        super();
    }

    @NonNull
    public ApiCall<List<StudyGoal>> goalsOf(@NonNull String date, @NonNull String zone) {
        return ApiClient.get().api().studyGoals(date, zone);
    }

    @NonNull
    public ApiCall<List<StudyGoalWeekDay>> week(@NonNull String start, @NonNull String zone) {
        return ApiClient.get().api().studyGoalWeek(start, zone);
    }

    @NonNull
    public ApiCall<StudyGoal> create(@NonNull StudyGoalBody body, @NonNull String zone) {
        return ApiClient.get().api().createStudyGoal(body, zone);
    }

    @NonNull
    public ApiCall<StudyGoal> update(
            long id,
            @NonNull UpdateStudyGoalBody body,
            @NonNull String zone
    ) {
        return ApiClient.get().api().updateStudyGoal(id, body, zone);
    }

    @NonNull
    public ApiCall<Void> delete(long id) {
        return ApiClient.get().api().deleteStudyGoal(id);
    }
}
