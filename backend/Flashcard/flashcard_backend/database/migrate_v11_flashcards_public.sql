-- ==============================================================
-- Migration v11: Study service - moi bo flashcard deu cong khai
--
--   sudo -u postgres psql -d studyy_dtb -f migrate_v11_flashcards_public.sql
--   (hoac chay bang role ung dung)
--
-- IDEMPOTENT. Can migrate_v9_flashcards.sql da chay.
-- Service luon ghi PUBLIC khi tao/sua bo the. File nay doi mac dinh cua cot
-- va dua cac bo cu dang PRIVATE ve PUBLIC de nguoi khac thay duoc.
--
-- THU TU TRIEN KHAI: chay file nay NGAY TRUOC khi deploy jar Flashcard moi. Neu jar cu
-- con chay sau khi migrate, app cu co the tao lai hang PRIVATE; neu jar moi chay truoc,
-- bo PRIVATE cu van an cho den khi chu bo sua no (khi do bo tu thanh PUBLIC).
-- KHONG HOAN TAC DUOC: khong luu lai bo nao tung la PRIVATE. Sao luu bang truoc neu can.
-- ==============================================================

BEGIN;

ALTER TABLE study.flashcard_sets ALTER COLUMN visibility SET DEFAULT 'PUBLIC';

UPDATE study.flashcard_sets SET visibility = 'PUBLIC' WHERE visibility <> 'PUBLIC';

COMMIT;
