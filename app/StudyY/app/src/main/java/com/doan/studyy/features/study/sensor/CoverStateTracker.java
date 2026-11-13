package com.doan.studyy.features.study.sensor;

import androidx.annotation.NonNull;

/**
 * Quyet dinh khi nao bao server "bi che" / "khong bi che".
 *
 * <h3>Vi sao tach thanh lop rieng</h3>
 * <p>Day la phan de sai nhat cua tinh nang, va sai o day khong bao gio hien ra
 * thanh loi: no chi lam so gio hoc sai. Tach khoi {@link FaceDownDetector}
 * (co {@code SensorManager} + {@code Handler}, khong chay duoc tren JVM) de
 * khoa lai bang test thuong.
 *
 * <h3>Bat bien quan trong nhat</h3>
 * <p>Moi lan bao {@code face-down} **phai** co dung mot lan {@code pick-up}
 * tuong ung. Neu bo qua {@code pick-up} (vi du loc "doan qua ngan"), phien
 * ket o trang thai {@code STUDYING} vinh vien: dong ho chay mai du nguoi dung
 * da nhac may len, va tong gio hoc phong len khong gioi han.
 *
 * <p>Nguoc lai, bao lap {@code face-down} hai lan lien tiep chi ton mot vong
 * mang (server idempotent), nen o day chong lap de giam nhieu.
 */
public final class CoverStateTracker {

    /** Noi nhan lenh; test tiem ban gia de dem so lan goi. */
    public interface Sink {

        /** Bat dau/tiep tuc tinh gio. */
        void faceDown();

        /** Tam dung va cong don thoi gian. */
        void pickUp();
    }

    /** Trang thai da bao gan nhat: {@code true} = dang bao "bi che". */
    private boolean covered;

    /**
     * Nap trang thai moi tu cam bien.
     *
     * @param coveredNow cam bien co dang bi che hay khong
     * @param sink       noi nhan lenh; chi bi goi khi trang thai **that su doi**
     * @return {@code true} khi co lenh duoc gui di
     */
    public boolean update(boolean coveredNow, @NonNull Sink sink) {

        if (coveredNow == covered) {
            return false;
        }

        covered = coveredNow;

        if (coveredNow) {
            sink.faceDown();
        } else {
            sink.pickUp();
        }

        return true;
    }

    /** Dang o trang thai "da bao bi che" hay khong. */
    public boolean isCovered() {
        return covered;
    }

    /**
     * Quen trang thai cu khi dung theo doi.
     *
     * <p>Lan {@code start} sau phai bao lai su kien dau tien, du no giong lan
     * truoc: nguoi dung co the da nhac may len trong luc service khong chay.
     */
    public void reset() {
        covered = false;
    }
}
