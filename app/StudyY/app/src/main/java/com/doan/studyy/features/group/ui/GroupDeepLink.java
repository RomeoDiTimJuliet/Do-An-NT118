package com.doan.studyy.features.group.ui;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.features.group.data.GroupState;

/**
 * Mở thẳng chi tiết nhóm hoặc tin nhắn nhóm từ thông báo: tải nhóm từ server (các màn nhóm đọc
 * {@link GroupState}) rồi điều hướng. Dùng cho bấm vào thông báo và cho màn Thông báo.
 */
public final class GroupDeepLink {

    private GroupDeepLink() {
    }

    public static void open(
            @NonNull Context context,
            @NonNull NavController navController,
            long groupId,
            boolean chat
    ) {
        Context app = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            try {
                GroupRemote group = ApiClient.get().api().group(groupId).execute();
                if (group == null) {
                    return;
                }
                main.post(() -> {
                    GroupState.set(group);
                    int dest = chat ? R.id.cl_message_chat_root : R.id.cl_group_details_root;
                    NavOptions options = navController.getCurrentDestination() != null
                            && navController.getCurrentDestination().getId() == dest
                            ? new NavOptions.Builder().setPopUpTo(dest, true).build()
                            : null;
                    NavRoutes.navigate(navController, dest, options, null);
                });
            } catch (ApiException e) {
                main.post(() -> Toast.makeText(app, e.getUserMessage(), Toast.LENGTH_SHORT).show());
            }
        }, "group-deeplink").start();
    }
}
