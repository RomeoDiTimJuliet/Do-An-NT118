package com.doan.studyy.features.auth.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Callback của {@link GoogleSignInClient} phải chạy trên main thread.
 *
 * <h2>Lỗi đã xảy ra</h2>
 * <p>Lớp này tự tạo một {@code Executor} chạy trên thread nền
 * ({@code studyy-google-signin}) rồi truyền nó cho
 * {@code CredentialManager.getCredentialAsync(...)}. Javadoc của lớp vẫn hứa
 * "callback trên main thread", nên {@code LoginFragment} cập nhật view ngay
 * trong callback — đúng như mọi callback Android khác:
 * <pre>
 * FATAL EXCEPTION: studyy-google-signin
 * android.view.ViewRootImpl$CalledFromWrongThreadException:
 *   Only the original thread that created a view hierarchy can touch its views.
 *     at ViewGroup.focusableViewAvailable(ViewGroup.java:984)
 *     at View.setFlags(View.java:18860)
 * </pre>
 * <p>Người dùng thấy: bấm "Tiếp tục với Google", app <strong>tắt ngay</strong> không thông
 * báo. Build vẫn xanh, unit test vẫn xanh, vì không có gì sai về kiểu.
 *
 * <h2>Test này khóa gì</h2>
 * <p>Không có Robolectric trong dự án, nên kiểm tra ở mức mã nguồn: file này
 * phải lấy executor từ {@code ContextCompat.getMainExecutor(...)} và không được
 * tự tạo executor chạy nền. Cách kiểm tra thô hơn so với chạy thật, nhưng bắt
 * đúng lỗi vừa rồi và không thể lọt qua nếu ai đó "tối ưu" bằng cách đưa
 * callback về thread nền lần nữa.
 */
public final class GoogleSignInExecutorTest {

    private static final File SOURCE = new File(
            "src/main/java/com/doan/studyy/features/auth/data/GoogleSignInClient.java");

    @Test
    public void callbackChayTrenMainThread() throws Exception {

        assertTrue("không thấy file nguồn: " + SOURCE.getAbsolutePath(),
                SOURCE.exists());

        String source = new String(
                Files.readAllBytes(SOURCE.toPath()),
                StandardCharsets.UTF_8
        );

        String withoutComments = source.replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("(?m)//.*$", "");

        assertTrue(
                "GoogleSignInClient phải lấy executor từ "
                        + "ContextCompat.getMainExecutor(...) để callback chạy trên main thread",
                withoutComments.contains("getMainExecutor")
        );

        assertFalse(
                "GoogleSignInClient không được tự tạo executor chạy nền: callback sẽ "
                        + "chạm vào view từ thread khác và ném CalledFromWrongThreadException",
                withoutComments.contains("newSingleThreadExecutor")
        );

        assertFalse(
                "GoogleSignInClient không được dùng Executors.* để chạy callback",
                withoutComments.contains("Executors.")
        );

        // Executor vẫn được truyền vào getCredentialAsync — bỏ nó đi thì
        // Credential Manager dùng executor mặc định, không còn là lựa chọn của
        // mình nữa.
        assertTrue(
                "phải truyền executor đã chọn vào getCredentialAsync",
                withoutComments.contains("getCredentialAsync")
        );
    }
}
