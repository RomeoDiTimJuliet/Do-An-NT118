package com.doan.studyy.features.auth.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Callback cua {@link GoogleSignInClient} phai chay tren main thread.
 *
 * <h3>Loi da xay ra</h3>
 * <p>Lop nay tu tao mot {@code Executor} chay tren thread nen
 * ({@code studyy-google-signin}) roi truyen no cho
 * {@code CredentialManager.getCredentialAsync(...)}. Javadoc cua lop van hua
 * "callback tren main thread", nen {@code LoginFragment} cap nhat view ngay
 * trong callback — dung nhu moi callback Android khac:
 * <pre>
 * FATAL EXCEPTION: studyy-google-signin
 * android.view.ViewRootImpl$CalledFromWrongThreadException:
 *   Only the original thread that created a view hierarchy can touch its views.
 *     at ViewGroup.focusableViewAvailable(ViewGroup.java:984)
 *     at View.setFlags(View.java:18860)
 * </pre>
 * <p>Nguoi dung thay: bam "Tiep tuc voi Google", app **tat ngay** khong thong
 * bao. Build van xanh, unit test van xanh, vi khong co gi sai ve kieu.
 *
 * <h3>Test nay khoa gi</h3>
 * <p>Khong co Robolectric trong du an, nen kiem tra o muc ma nguon: file nay
 * phai lay executor tu {@code ContextCompat.getMainExecutor(...)} va khong duoc
 * tu tao executor chay nen. Cach kiem tra tho hon so voi chay that, nhung bat
 * dung loi vua roi va khong the lot qua neu ai do "toi uu" bang cach dua
 * callback ve thread nen lan nua.
 */
public final class GoogleSignInExecutorTest {

    private static final File SOURCE = new File(
            "src/main/java/com/doan/studyy/features/auth/data/GoogleSignInClient.java");

    @Test
    public void callbackChayTrenMainThread() throws Exception {

        assertTrue("khong thay file nguon: " + SOURCE.getAbsolutePath(),
                SOURCE.exists());

        String source = new String(
                Files.readAllBytes(SOURCE.toPath()),
                StandardCharsets.UTF_8
        );

        String withoutComments = source.replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("(?m)//.*$", "");

        assertTrue(
                "GoogleSignInClient phai lay executor tu "
                        + "ContextCompat.getMainExecutor(...) de callback chay tren main thread",
                withoutComments.contains("getMainExecutor")
        );

        assertFalse(
                "GoogleSignInClient khong duoc tu tao executor chay nen: callback se "
                        + "cham vao view tu thread khac va nem CalledFromWrongThreadException",
                withoutComments.contains("newSingleThreadExecutor")
        );

        assertFalse(
                "GoogleSignInClient khong duoc dung Executors.* de chay callback",
                withoutComments.contains("Executors.")
        );

        // Executor van duoc truyen vao getCredentialAsync — bo no di thi
        // Credential Manager dung executor mac dinh, khong con la lua chon cua
        // minh nua.
        assertTrue(
                "phai truyen executor da chon vao getCredentialAsync",
                withoutComments.contains("getCredentialAsync")
        );
    }
}
