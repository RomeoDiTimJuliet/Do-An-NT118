package com.doan.studyy.features.flashcard.ui;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S03FlashcardImportFragmentBinding;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardCreateViewModel;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Man hinh "Nhap the" (module 3), ban so luoc.
 *
 * <p>Cham vao o tai tep de chon {@code .txt}, {@code .md} hoac {@code .csv};
 * noi dung duoc gui nguyen van cho server tach thanh the va tao bo moi.
 * Giao dien chi tiet de nguoi lam giao dien hoan thien.
 */
public final class FlashcardImportFragment extends BaseScreenFragment {

    /** Khop {@code FlashcardImportParser.MAX_BYTES} cua study service. */
    private static final int MAX_BYTES = 5 * 1024 * 1024;

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private S03FlashcardImportFragmentBinding binding;
    private FlashcardCreateViewModel viewModel;

    private final ActivityResultLauncher<String> picker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onPicked);

    public FlashcardImportFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S03FlashcardImportFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(FlashcardCreateViewModel.class);

        binding.clFlashcardUploadCard.setOnClickListener(v -> picker.launch("*/*"));

        viewModel.getSaveState().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null && resource.isSuccess()) {
                NavController controller = NavHostFragment.findNavController(this);
                if (!controller.popBackStack(R.id.cl_flashcard_lib_root, false)) {
                    controller.popBackStack();
                }
            }
        });
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                toast(error.getUserMessage());
                viewModel.clearError();
            }
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void onPicked(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }

        final android.content.Context app = requireContext().getApplicationContext();
        final String filename = displayName(app, uri);

        IO.execute(() -> {
            byte[] data;
            try (InputStream in = app.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    post(() -> toast("Không đọc được tệp"));
                    return;
                }
                // Khong dung InputStream.readNBytes (API 33): minSdk la 24.
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    if (out.size() > MAX_BYTES) {
                        break;
                    }
                }
                data = out.toByteArray();
            } catch (IOException | SecurityException e) {
                post(() -> toast("Không đọc được tệp"));
                return;
            }

            if (data.length > MAX_BYTES) {
                post(() -> toast("Tệp nhập tối đa 5 MB"));
                return;
            }

            post(() -> {
                if (viewModel != null) {
                    viewModel.importFile(filename, null, data);
                }
            });
        });
    }

    @NonNull
    private static String displayName(@NonNull android.content.Context context, @NonNull Uri uri) {
        try (Cursor cursor = context.getContentResolver()
                .query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && !name.isEmpty()) {
                    return name;
                }
            }
        } catch (RuntimeException ignored) {
            // Provider khong tra ten: dung ten cuoi cua duong dan.
        }
        String last = uri.getLastPathSegment();
        return last == null ? "import" : last;
    }

    /** Chay tren luong chinh neu Fragment con gan vao man hinh. */
    private void post(@NonNull Runnable action) {
        View root = binding == null ? null : binding.getRoot();
        if (root != null) {
            root.post(action);
        }
    }

    private void toast(@NonNull String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
        }
    }
}
