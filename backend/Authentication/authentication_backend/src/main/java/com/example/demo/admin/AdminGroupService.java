package com.example.demo.admin;

import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.admin.AdminContentDTO.BlockView;
import com.example.demo.admin.AdminContentDTO.GroupCreate;
import com.example.demo.admin.AdminContentDTO.GroupDetail;
import com.example.demo.admin.AdminContentDTO.GroupRow;
import com.example.demo.admin.AdminContentDTO.GroupUpdate;
import com.example.demo.admin.AdminContentDTO.MemberView;
import com.example.demo.common.PageResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Quan tri nhom hoc (schema {@code grp}) bang SQL truc tiep. Xoa nhom giong
 * {@code GroupService.purge}: don tin nhan, file, chan, thanh vien roi danh dau {@code deleted_at}.
 */
@Service
public class AdminGroupService {

    private static final String SELECT = "SELECT g.id, g.code, g.owner_user_id, "
            + AdminSql.ownerName("g.owner_user_id") + " AS owner_name, "
            + "g.name, g.description, g.max_members, g.password_hash, g.created_at, "
            + "(SELECT COUNT(*) FROM grp.group_members m WHERE m.group_id = g.id) AS member_count";

    private static final RowMapper<GroupRow> ROW = (rs, i) -> new GroupRow(
            rs.getLong("id"), rs.getString("code"), rs.getLong("owner_user_id"), rs.getString("owner_name"),
            rs.getString("name"), rs.getString("description"), rs.getInt("max_members"),
            rs.getLong("member_count"), rs.getString("password_hash") != null,
            AdminSql.ts(rs, "created_at"));

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JdbcTemplate jdbc;
    private final AdminAuditor auditor;

    public AdminGroupService(JdbcTemplate jdbc, AdminAuditor auditor) {
        this.jdbc = jdbc;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
    public PageResponse<GroupRow> list(String q, int page, int size) {
        var filter = AdminSql.Filter.of("g.deleted_at IS NULL", q, "g.name", "g.code", "g.description");
        return AdminSql.page(jdbc, SELECT, "grp.study_groups g", filter,
                "g.created_at DESC, g.id DESC", page, size, ROW);
    }

    @Transactional(readOnly = true)
    public GroupDetail get(long id) {
        GroupRow group = row(id);
        List<MemberView> members = jdbc.query(
                "SELECT user_id, display_name, role, joined_at FROM grp.group_members "
                        + "WHERE group_id = ? ORDER BY joined_at, id",
                (rs, i) -> new MemberView(rs.getLong("user_id"), rs.getString("display_name"),
                        rs.getString("role"), AdminSql.ts(rs, "joined_at")), id);
        List<BlockView> blocks = jdbc.query(
                "SELECT user_id, user_name, blocked_at FROM grp.group_blocks "
                        + "WHERE group_id = ? ORDER BY blocked_at DESC, id DESC",
                (rs, i) -> new BlockView(rs.getLong("user_id"), rs.getString("user_name"),
                        AdminSql.ts(rs, "blocked_at")), id);
        return new GroupDetail(group, members, blocks);
    }

    @Transactional
    public GroupDetail create(GroupCreate req, String admin) {
        long owner = AdminSql.resolveOwner(jdbc, req.ownerUserId());
        String ownerName = owner == AdminSql.OFFICIAL_USER_ID ? AdminSql.OFFICIAL_NAME : userName(owner);
        String code = newCode();
        int max = req.maxMembers() == null ? 50 : req.maxMembers();
        String password = AdminSql.blankToNull(req.password());
        long id = AdminSql.insert(jdbc,
                "INSERT INTO grp.study_groups (code, owner_user_id, name, description, max_members, password_hash) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                code, owner, req.name().trim(),
                req.description() == null ? "" : req.description().trim(), max,
                password == null ? null : encoder.encode(password));
        jdbc.update("INSERT INTO grp.group_members (group_id, user_id, display_name, role) VALUES (?, ?, ?, 'OWNER')",
                id, owner, ownerName);
        auditor.log(admin, "GROUP_CREATED", target(id, req.name()),
                "Mã " + code + (owner == AdminSql.OFFICIAL_USER_ID ? " · " + AdminSql.OFFICIAL_NAME : ""));
        return get(id);
    }

    @Transactional
    public GroupDetail update(long id, GroupUpdate req, String admin) {
        GroupRow group = row(id);
        if (req.maxMembers() < group.memberCount()) {
            throw new IllegalArgumentException(
                    "Giới hạn thành viên không được nhỏ hơn số thành viên hiện có (" + group.memberCount() + ")");
        }
        jdbc.update("UPDATE grp.study_groups SET name = ?, description = ?, max_members = ? WHERE id = ?",
                req.name().trim(), req.description() == null ? "" : req.description().trim(),
                req.maxMembers(), id);
        String password = AdminSql.blankToNull(req.password());
        String detail = null;
        if (Boolean.TRUE.equals(req.clearPassword())) {
            jdbc.update("UPDATE grp.study_groups SET password_hash = NULL WHERE id = ?", id);
            detail = "Bỏ mật khẩu";
        } else if (password != null) {
            jdbc.update("UPDATE grp.study_groups SET password_hash = ? WHERE id = ?", encoder.encode(password), id);
            detail = "Đổi mật khẩu";
        }
        auditor.log(admin, "GROUP_UPDATED", target(id, req.name()), detail);
        return get(id);
    }

    @Transactional
    public void delete(long id, String admin) {
        GroupRow group = row(id);
        jdbc.update("DELETE FROM grp.group_message_files WHERE message_id IN "
                + "(SELECT id FROM grp.group_messages WHERE group_id = ?)", id);
        jdbc.update("DELETE FROM grp.group_messages WHERE group_id = ?", id);
        jdbc.update("DELETE FROM grp.group_blocks WHERE group_id = ?", id);
        jdbc.update("DELETE FROM grp.group_members WHERE group_id = ?", id);
        jdbc.update("UPDATE grp.study_groups SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?", id);
        auditor.log(admin, "GROUP_DELETED", target(id, group.name()), group.memberCount() + " thành viên");
    }

    @Transactional
    public GroupDetail removeMember(long groupId, long userId, String admin) {
        GroupRow group = row(groupId);
        List<String> roles = jdbc.queryForList(
                "SELECT role FROM grp.group_members WHERE group_id = ? AND user_id = ?",
                String.class, groupId, userId);
        if (roles.isEmpty()) {
            throw new AppException(ErrorCode.NOT_FOUND, "Người này không ở trong nhóm");
        }
        if ("OWNER".equals(roles.get(0)) || userId == group.ownerUserId()) {
            throw new IllegalArgumentException("Không xóa được chủ nhóm. Xóa cả nhóm hoặc đổi chủ trước.");
        }
        jdbc.update("DELETE FROM grp.group_members WHERE group_id = ? AND user_id = ?", groupId, userId);
        auditor.log(admin, "GROUP_MEMBER_REMOVED", target(groupId, group.name()), "Người dùng #" + userId);
        return get(groupId);
    }

    @Transactional
    public GroupDetail unblock(long groupId, long userId, String admin) {
        GroupRow group = row(groupId);
        int n = jdbc.update("DELETE FROM grp.group_blocks WHERE group_id = ? AND user_id = ?", groupId, userId);
        if (n == 0) {
            throw new AppException(ErrorCode.NOT_FOUND, "Người này không nằm trong danh sách chặn");
        }
        auditor.log(admin, "GROUP_UNBLOCKED", target(groupId, group.name()), "Người dùng #" + userId);
        return get(groupId);
    }

    // ------------------------------------------------------------------

    private GroupRow row(long id) {
        List<GroupRow> rows = jdbc.query(
                SELECT + " FROM grp.study_groups g WHERE g.id = ? AND g.deleted_at IS NULL", ROW, id);
        if (rows.isEmpty()) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy nhóm");
        }
        return rows.get(0);
    }

    private String userName(long userId) {
        List<String> names = jdbc.queryForList(
                "SELECT trim(concat(last_name, ' ', first_name)) FROM users WHERE id = ?", String.class, userId);
        if (names.isEmpty()) {
            throw new IllegalArgumentException("Không có người dùng #" + userId);
        }
        String name = names.get(0);
        return name == null || name.isBlank() ? "Thành viên " + userId : name;
    }

    private String newCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String code = AdminSql.randomCode(6);
            Integer n = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM grp.study_groups WHERE code = ?", Integer.class, code);
            if (n != null && n == 0) {
                return code;
            }
        }
        throw new IllegalStateException("Không tạo được mã nhóm, thử lại");
    }

    private static String target(long id, String name) {
        return "Nhóm #" + id + " \"" + name.trim() + "\"";
    }
}
